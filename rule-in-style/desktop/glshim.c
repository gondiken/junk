// Offscreen OpenGL ES 3 for desktop checks: surfaceless EGL and the calls of rule.gfx.Gl.
#include <EGL/egl.h>
#include <EGL/eglext.h>
#include <GLES3/gl3.h>
#include <jni.h>
#include <stdio.h>
#include <stdlib.h>
#define F(r, n) JNIEXPORT r JNICALL Java_rule_desktop_DesktopGl_##n
static GLuint fbo, vbo, ibo;
static int W, H;
static void check(const char *w) { GLenum e = glGetError(); if (e) { fprintf(stderr, "GL error %x in %s\n", e, w); exit(3); } }
static GLuint texture(int w, int h, void *p, int mips) {
  GLuint t; glGenTextures(1, &t); glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, t); glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
  glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, p);
  if (mips) glGenerateMipmap(GL_TEXTURE_2D);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, mips ? GL_LINEAR_MIPMAP_LINEAR : GL_LINEAR);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
  return t; }
static GLuint frame(GLuint t) { GLuint f; glGenFramebuffers(1, &f); glBindFramebuffer(GL_FRAMEBUFFER, f);
  glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, t, 0); return f; }
F(void, init)(JNIEnv *j, jclass c, jint w, jint h) {
  PFNEGLGETPLATFORMDISPLAYEXTPROC gp = (void *)eglGetProcAddress("eglGetPlatformDisplayEXT");
  EGLDisplay d = gp(EGL_PLATFORM_SURFACELESS_MESA, EGL_DEFAULT_DISPLAY, NULL);
  if (!eglInitialize(d, NULL, NULL)) { fprintf(stderr, "no EGL\n"); exit(2); }
  eglBindAPI(EGL_OPENGL_ES_API);
  EGLint ca[] = {EGL_RENDERABLE_TYPE, EGL_OPENGL_ES3_BIT, EGL_SURFACE_TYPE, 0, EGL_NONE}; EGLConfig cf; EGLint n;
  eglChooseConfig(d, ca, &cf, 1, &n);
  EGLint xa[] = {EGL_CONTEXT_CLIENT_VERSION, 3, EGL_NONE};
  if (!eglMakeCurrent(d, EGL_NO_SURFACE, EGL_NO_SURFACE, eglCreateContext(d, cf, EGL_NO_CONTEXT, xa))) { fprintf(stderr, "no ES 3\n"); exit(2); }
  W = w; H = h; fbo = frame(texture(w, h, 0, 0));
  GLushort *q = malloc(16384 * 12); for (int i = 0; i < 16384; i++) { GLushort v[] = {i*4, i*4+1, i*4+2, i*4, i*4+2, i*4+3}; for (int k = 0; k < 6; k++) q[i*6+k] = v[k]; }
  glGenBuffers(1, &vbo); glGenBuffers(1, &ibo); glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, ibo); glBufferData(GL_ELEMENT_ARRAY_BUFFER, 16384 * 12, q, GL_STATIC_DRAW); free(q);
  glEnable(GL_BLEND); glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_ALPHA); check("init"); }
F(void, read)(JNIEnv *j, jclass c, jbyteArray o) { check("frame"); glBindFramebuffer(GL_FRAMEBUFFER, fbo); glPixelStorei(GL_PACK_ALIGNMENT, 1);
  jbyte *p = (*j)->GetByteArrayElements(j, o, 0); glReadPixels(0, 0, W, H, GL_RGBA, GL_UNSIGNED_BYTE, p); (*j)->ReleaseByteArrayElements(j, o, p, 0); }
static GLuint sh(GLenum t, const char *s) { GLuint x = glCreateShader(t); glShaderSource(x, 1, &s, 0); glCompileShader(x); GLint ok; glGetShaderiv(x, GL_COMPILE_STATUS, &ok);
  if (!ok) { char b[4000]; glGetShaderInfoLog(x, 4000, 0, b); fprintf(stderr, "shader: %s\n%s\n", b, s); exit(4); } return x; }
F(jint, prog)(JNIEnv *j, jclass c, jstring v, jstring f) {
  GLuint p = glCreateProgram(); glAttachShader(p, sh(GL_VERTEX_SHADER, (*j)->GetStringUTFChars(j, v, 0))); glAttachShader(p, sh(GL_FRAGMENT_SHADER, (*j)->GetStringUTFChars(j, f, 0)));
  const char *a[] = {"aAt", "aUv", "aTurn", "aOne", "aTwo"}; for (int i = 0; i < 5; i++) glBindAttribLocation(p, i, a[i]);
  glLinkProgram(p); GLint ok; glGetProgramiv(p, GL_LINK_STATUS, &ok); if (!ok) { fprintf(stderr, "link\n"); exit(4); } return p; }
F(jint, uni)(JNIEnv *j, jclass c, jint p, jstring s) { return glGetUniformLocation(p, (*j)->GetStringUTFChars(j, s, 0)); }
F(void, useP)(JNIEnv *j, jclass c, jint p) { glUseProgram(p); }
F(void, u4)(JNIEnv *j, jclass c, jint l, jfloat a, jfloat b, jfloat d, jfloat e) { glUniform4f(l, a, b, d, e); }
F(void, u1i)(JNIEnv *j, jclass c, jint l, jint u) { glUniform1i(l, u); }
F(jint, tex)(JNIEnv *j, jclass c, jint w, jint h, jbyteArray a, jboolean m) {
  jbyte *p = a ? (*j)->GetByteArrayElements(j, a, 0) : 0; GLuint t = texture(w, h, p, m); if (a) (*j)->ReleaseByteArrayElements(j, a, p, JNI_ABORT); check("texture"); return t; }
F(void, targ)(JNIEnv *j, jclass c, jint w, jint h, jintArray o) { jint v[2]; v[1] = texture(w, h, 0, 0); v[0] = frame(v[1]); (*j)->SetIntArrayRegion(j, o, 0, 2, v); check("target"); }
F(void, delT)(JNIEnv *j, jclass c, jint f, jint t) { GLuint a = f, b = t; glDeleteFramebuffers(1, &a); glDeleteTextures(1, &b); }
F(void, bindT)(JNIEnv *j, jclass c, jint u, jint t) { glActiveTexture(GL_TEXTURE0 + u); glBindTexture(GL_TEXTURE_2D, t); }
F(void, intoT)(JNIEnv *j, jclass c, jint f, jint w, jint h) { glBindFramebuffer(GL_FRAMEBUFFER, f < 0 ? fbo : f); if (f < 0) glViewport(0, 0, W, H); else glViewport(0, 0, w, h); }
F(void, clr)(JNIEnv *j, jclass c, jfloat r, jfloat g, jfloat b, jfloat a) { glClearColor(r, g, b, a); glClear(GL_COLOR_BUFFER_BIT); }
static void draw(int n) {
  for (int s = 0; s < n; s += 65536) { long o = s * 32L; int m = n - s < 65536 ? n - s : 65536;
    for (int i = 0; i < 5; i++) { glEnableVertexAttribArray(i); if (i < 3) glVertexAttribPointer(i, 2, GL_FLOAT, 0, 32, (void *)(o + i * 8)); else glVertexAttribPointer(i, 4, GL_UNSIGNED_BYTE, 1, 32, (void *)(o + 24 + (i - 3) * 4)); }
    glDrawElements(GL_TRIANGLES, m / 4 * 6, GL_UNSIGNED_SHORT, 0); } }
F(void, quad)(JNIEnv *j, jclass c, jintArray a, jint n) {
  jint *p = (*j)->GetIntArrayElements(j, a, 0); glBindBuffer(GL_ARRAY_BUFFER, vbo); glBufferData(GL_ARRAY_BUFFER, n * 32L, p, GL_STREAM_DRAW); (*j)->ReleaseIntArrayElements(j, a, p, JNI_ABORT);
  draw(n);
  check("quads"); }
F(void, delTex)(JNIEnv *j, jclass c, jint t) { GLuint b = t; glDeleteTextures(1, &b); }
F(void, rep)(JNIEnv *j, jclass c, jint t) { glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, t); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_REPEAT); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_REPEAT); }
F(void, renewT)(JNIEnv *j, jclass c, jint t, jint w, jint y, jint rows, jintArray a) { glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, t); jint *p = (*j)->GetIntArrayElements(j, a, 0);
  glTexSubImage2D(GL_TEXTURE_2D, 0, 0, y, w, rows, GL_RGBA, GL_UNSIGNED_BYTE, p + (long) w * y); (*j)->ReleaseIntArrayElements(j, a, p, JNI_ABORT); check("renew"); }
F(void, mip)(JNIEnv *j, jclass c, jint t) { glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, t); glGenerateMipmap(GL_TEXTURE_2D); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR); check("mips"); }
F(jint, fld)(JNIEnv *j, jclass c, jint w, jint h) { GLuint t = texture(1, 1, 0, 0); glTexImage2D(GL_TEXTURE_2D, 0, GL_R16F, w, h, 0, GL_RED, GL_FLOAT, 0); check("field"); return t; }
F(void, renewF)(JNIEnv *j, jclass c, jint t, jint w, jint h, jfloatArray a) { glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, t); jfloat *p = (*j)->GetFloatArrayElements(j, a, 0);
  glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, w, h, GL_RED, GL_FLOAT, p); (*j)->ReleaseFloatArrayElements(j, a, p, JNI_ABORT); check("renewField"); }
F(jint, keepB)(JNIEnv *j, jclass c, jint b, jintArray a, jint n) { GLuint g = b; if (!g) glGenBuffers(1, &g); jint *p = (*j)->GetIntArrayElements(j, a, 0); glBindBuffer(GL_ARRAY_BUFFER, g);
  glBufferData(GL_ARRAY_BUFFER, n * 32L, p, GL_STATIC_DRAW); (*j)->ReleaseIntArrayElements(j, a, p, JNI_ABORT); return g; }
F(void, keptB)(JNIEnv *j, jclass c, jint b, jint n) { glBindBuffer(GL_ARRAY_BUFFER, b); draw(n); check("kept"); }
F(void, forgetB)(JNIEnv *j, jclass c, jint b) { GLuint g = b; glDeleteBuffers(1, &g); }
