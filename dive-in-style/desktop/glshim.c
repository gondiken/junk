// Offscreen OpenGL ES 2 for desktop checks: surfaceless EGL and the calls of dive.gfx.Gl.
#include <EGL/egl.h>
#include <EGL/eglext.h>
#include <GLES2/gl2.h>
#include <jni.h>
#include <stdio.h>
#include <stdlib.h>
#define F(r, n) JNIEXPORT r JNICALL Java_dive_desktop_DesktopGl_##n
static GLuint fbo, vbo, now;
static int W, H, NH;
static void check(const char *w) { GLenum e = glGetError(); if (e) { fprintf(stderr, "GL error %x in %s\n", e, w); exit(3); } }
static GLuint texture(int w, int h, void *p, int rep) {
  GLuint t; glGenTextures(1, &t); glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, t); glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
  glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, p);
  if (rep) glGenerateMipmap(GL_TEXTURE_2D);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, rep ? GL_LINEAR_MIPMAP_LINEAR : GL_LINEAR);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
  GLint wr = rep ? GL_REPEAT : GL_CLAMP_TO_EDGE; glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, wr); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, wr);
  return t; }
static GLuint frame(GLuint t) { GLuint f; glGenFramebuffers(1, &f); glBindFramebuffer(GL_FRAMEBUFFER, f);
  glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, t, 0);
  if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE) { fprintf(stderr, "sheet\n"); exit(5); } return f; }
F(void, init)(JNIEnv *j, jclass c, jint w, jint h) {
  PFNEGLGETPLATFORMDISPLAYEXTPROC gp = (void *)eglGetProcAddress("eglGetPlatformDisplayEXT");
  EGLDisplay d = gp(EGL_PLATFORM_SURFACELESS_MESA, EGL_DEFAULT_DISPLAY, NULL);
  if (!eglInitialize(d, NULL, NULL)) { fprintf(stderr, "no EGL\n"); exit(2); }
  eglBindAPI(EGL_OPENGL_ES_API);
  EGLint ca[] = {EGL_RENDERABLE_TYPE, EGL_OPENGL_ES2_BIT, EGL_SURFACE_TYPE, 0, EGL_NONE}; EGLConfig cf; EGLint n;
  eglChooseConfig(d, ca, &cf, 1, &n);
  EGLint xa[] = {EGL_CONTEXT_CLIENT_VERSION, 2, EGL_NONE};
  eglMakeCurrent(d, EGL_NO_SURFACE, EGL_NO_SURFACE, eglCreateContext(d, cf, EGL_NO_CONTEXT, xa));
  W = w; H = h; fbo = now = frame(texture(w, h, 0, 0));
  glGenBuffers(1, &vbo);
  glEnable(GL_BLEND); glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_ALPHA); check("init"); }
F(void, read)(JNIEnv *j, jclass c, jbyteArray o) { check("frame"); glBindFramebuffer(GL_FRAMEBUFFER, fbo); glPixelStorei(GL_PACK_ALIGNMENT, 1);
  jbyte *p = (*j)->GetByteArrayElements(j, o, 0); glReadPixels(0, 0, W, H, GL_RGBA, GL_UNSIGNED_BYTE, p); (*j)->ReleaseByteArrayElements(j, o, p, 0); }
static GLuint sh(GLenum t, const char *s) { GLuint x = glCreateShader(t); glShaderSource(x, 1, &s, 0); glCompileShader(x); GLint ok; glGetShaderiv(x, GL_COMPILE_STATUS, &ok);
  if (!ok) { char b[4000]; glGetShaderInfoLog(x, 4000, 0, b); fprintf(stderr, "shader: %s\n%s\n", b, s); exit(4); } return x; }
F(jint, prog)(JNIEnv *j, jclass c, jstring v, jstring f) {
  GLuint p = glCreateProgram(); glAttachShader(p, sh(GL_VERTEX_SHADER, (*j)->GetStringUTFChars(j, v, 0))); glAttachShader(p, sh(GL_FRAGMENT_SHADER, (*j)->GetStringUTFChars(j, f, 0)));
  const char *a[] = {"aAt", "aTwo", "aThree", "aMore"}; for (int i = 0; i < 4; i++) glBindAttribLocation(p, i, a[i]);
  glLinkProgram(p); GLint ok; glGetProgramiv(p, GL_LINK_STATUS, &ok); if (!ok) { fprintf(stderr, "link\n"); exit(4); } return p; }
F(jint, uni)(JNIEnv *j, jclass c, jint p, jstring s) { return glGetUniformLocation(p, (*j)->GetStringUTFChars(j, s, 0)); }
F(void, useP)(JNIEnv *j, jclass c, jint p) { glUseProgram(p); }
F(void, u4)(JNIEnv *j, jclass c, jint l, jfloat a, jfloat b, jfloat d, jfloat e) { glUniform4f(l, a, b, d, e); }
F(void, u1i)(JNIEnv *j, jclass c, jint l, jint u) { glUniform1i(l, u); }
F(jint, tex)(JNIEnv *j, jclass c, jint w, jint h, jbyteArray a) {
  jbyte *p = (*j)->GetByteArrayElements(j, a, 0); GLuint t = texture(w, h, p, 1); (*j)->ReleaseByteArrayElements(j, a, p, JNI_ABORT); check("texture"); return t; }
F(void, sheetN)(JNIEnv *j, jclass c, jint w, jint h, jintArray o) { GLuint t = texture(w, h, 0, 0); jint r[2] = {t, frame(t)}; (*j)->SetIntArrayRegion(j, o, 0, 2, r); check("sheet"); }
F(void, delS)(JNIEnv *j, jclass c, jint t, jint f) { GLuint b = t, g = f; glDeleteTextures(1, &b); glDeleteFramebuffers(1, &g); }
F(void, ontoN)(JNIEnv *j, jclass c, jint f, jint w, jint h) { glDisable(GL_SCISSOR_TEST); now = f < 0 ? fbo : f; NH = h; glBindFramebuffer(GL_FRAMEBUFFER, now); glViewport(0, 0, w, h); }
F(void, bindT)(JNIEnv *j, jclass c, jint u, jint t) { glActiveTexture(GL_TEXTURE0 + u); glBindTexture(GL_TEXTURE_2D, t); }
F(void, clr)(JNIEnv *j, jclass c, jfloat r, jfloat g, jfloat b) { glClearColor(r, g, b, 1); glClear(GL_COLOR_BUFFER_BIT); }
F(void, bandN)(JNIEnv *j, jclass c, jint a, jint b) { if (b < 0) { glDisable(GL_SCISSOR_TEST); return; } glEnable(GL_SCISSOR_TEST); glScissor(0, NH - b, 8192, b > a ? b - a : 0); }
F(void, paintN)(JNIEnv *j, jclass c, jintArray a, jint n) {
  jint *p = (*j)->GetIntArrayElements(j, a, 0); glBindBuffer(GL_ARRAY_BUFFER, vbo); glBufferData(GL_ARRAY_BUFFER, n * 12L, p, GL_STREAM_DRAW); (*j)->ReleaseIntArrayElements(j, a, p, JNI_ABORT);
  glEnableVertexAttribArray(0); glEnableVertexAttribArray(1); glDisableVertexAttribArray(2); glDisableVertexAttribArray(3);
  glVertexAttribPointer(0, 2, GL_FLOAT, 0, 12, 0); glVertexAttribPointer(1, 4, GL_UNSIGNED_BYTE, 1, 12, (void *)8);
  glDrawArrays(GL_TRIANGLES, 0, n); check("paint"); }
F(void, solidN)(JNIEnv *j, jclass c, jfloatArray a, jint n) {
  jfloat *p = (*j)->GetFloatArrayElements(j, a, 0); glBindBuffer(GL_ARRAY_BUFFER, vbo); glBufferData(GL_ARRAY_BUFFER, n * 36L, p, GL_STREAM_DRAW); (*j)->ReleaseFloatArrayElements(j, a, p, JNI_ABORT);
  int k[] = {2, 2, 3, 2}, o = 0; for (int i = 0; i < 4; i++) { glEnableVertexAttribArray(i); glVertexAttribPointer(i, k[i], GL_FLOAT, 0, 36, (void *)(long)(o * 4)); o += k[i]; }
  glDrawArrays(GL_TRIANGLES, 0, n); check("solid"); }
