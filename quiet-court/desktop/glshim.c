// Offscreen OpenGL ES 2 for desktop checks: EGL surfaceless context, multisampled framebuffer, JNI entry points.
#include <EGL/egl.h>
#include <EGL/eglext.h>
#include <GLES3/gl3.h>
#include <jni.h>
#include <stdio.h>
#include <stdlib.h>
#define F(r, n) JNIEXPORT r JNICALL Java_qc_desktop_DesktopGl_##n
static GLuint fbo, resolve;
static int W, H;
static void check(const char *w) { GLenum e = glGetError(); if (e) { fprintf(stderr, "GL error %x in %s\n", e, w); exit(3); } }
F(void, init)(JNIEnv *j, jclass c, jint w, jint h) {
  PFNEGLGETPLATFORMDISPLAYEXTPROC gp = (void *)eglGetProcAddress("eglGetPlatformDisplayEXT");
  EGLDisplay d = gp(EGL_PLATFORM_SURFACELESS_MESA, EGL_DEFAULT_DISPLAY, NULL);
  if (!eglInitialize(d, NULL, NULL)) { fprintf(stderr, "no EGL\n"); exit(2); }
  eglBindAPI(EGL_OPENGL_ES_API);
  EGLint ca[] = {EGL_RENDERABLE_TYPE, EGL_OPENGL_ES2_BIT, EGL_SURFACE_TYPE, 0, EGL_NONE}; EGLConfig cf; EGLint n;
  eglChooseConfig(d, ca, &cf, 1, &n);
  EGLint xa[] = {EGL_CONTEXT_CLIENT_VERSION, 3, EGL_NONE};
  EGLContext x = eglCreateContext(d, cf, EGL_NO_CONTEXT, xa);
  eglMakeCurrent(d, EGL_NO_SURFACE, EGL_NO_SURFACE, x);
  W = w; H = h;
  GLuint r[3];
  glGenFramebuffers(1, &fbo); glBindFramebuffer(GL_FRAMEBUFFER, fbo); glGenRenderbuffers(3, r);
  glBindRenderbuffer(GL_RENDERBUFFER, r[0]); glRenderbufferStorageMultisample(GL_RENDERBUFFER, 4, GL_RGBA8, w, h);
  glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_RENDERBUFFER, r[0]);
  glBindRenderbuffer(GL_RENDERBUFFER, r[1]); glRenderbufferStorageMultisample(GL_RENDERBUFFER, 4, GL_DEPTH24_STENCIL8, w, h);
  glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_STENCIL_ATTACHMENT, GL_RENDERBUFFER, r[1]);
  glGenFramebuffers(1, &resolve); glBindFramebuffer(GL_FRAMEBUFFER, resolve);
  glBindRenderbuffer(GL_RENDERBUFFER, r[2]); glRenderbufferStorage(GL_RENDERBUFFER, GL_RGBA8, w, h);
  glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_RENDERBUFFER, r[2]);
  glBindFramebuffer(GL_FRAMEBUFFER, fbo); check("init");
}
F(void, read)(JNIEnv *j, jclass c, jbyteArray o) {
  check("frame");
  glBindFramebuffer(GL_DRAW_FRAMEBUFFER, resolve);
  glBlitFramebuffer(0, 0, W, H, 0, 0, W, H, GL_COLOR_BUFFER_BIT, GL_NEAREST);
  glBindFramebuffer(GL_READ_FRAMEBUFFER, resolve); glPixelStorei(GL_PACK_ALIGNMENT, 1);
  jbyte *p = (*j)->GetByteArrayElements(j, o, 0); glReadPixels(0, 0, W, H, GL_RGBA, GL_UNSIGNED_BYTE, p);
  (*j)->ReleaseByteArrayElements(j, o, p, 0); glBindFramebuffer(GL_FRAMEBUFFER, fbo); check("read");
}
static GLuint sh(GLenum t, const char *s) {
  GLuint x = glCreateShader(t); glShaderSource(x, 1, &s, 0); glCompileShader(x); GLint ok; glGetShaderiv(x, GL_COMPILE_STATUS, &ok);
  if (!ok) { char b[4000]; glGetShaderInfoLog(x, 4000, 0, b); fprintf(stderr, "shader: %s\n%s\n", b, s); exit(4); } return x; }
F(jint, prog)(JNIEnv *j, jclass c, jstring v, jstring f, jobjectArray a) {
  const char *vs = (*j)->GetStringUTFChars(j, v, 0), *fs = (*j)->GetStringUTFChars(j, f, 0);
  GLuint p = glCreateProgram(); glAttachShader(p, sh(GL_VERTEX_SHADER, vs)); glAttachShader(p, sh(GL_FRAGMENT_SHADER, fs));
  int n = (*j)->GetArrayLength(j, a);
  for (int i = 0; i < n; i++) { const char *s = (*j)->GetStringUTFChars(j, (*j)->GetObjectArrayElement(j, a, i), 0); glBindAttribLocation(p, i, s); }
  glLinkProgram(p); GLint ok; glGetProgramiv(p, GL_LINK_STATUS, &ok);
  if (!ok) { char b[4000]; glGetProgramInfoLog(p, 4000, 0, b); fprintf(stderr, "link: %s\n", b); exit(4); } return p; }
F(jint, uni)(JNIEnv *j, jclass c, jint p, jstring s) { return glGetUniformLocation(p, (*j)->GetStringUTFChars(j, s, 0)); }
F(void, useP)(JNIEnv *j, jclass c, jint p) { glUseProgram(p); }
F(void, u4)(JNIEnv *j, jclass c, jint l, jint n, jfloatArray a) { jfloat *p = (*j)->GetFloatArrayElements(j, a, 0); glUniform4fv(l, n, p); (*j)->ReleaseFloatArrayElements(j, a, p, JNI_ABORT); }
F(void, u1)(JNIEnv *j, jclass c, jint l, jfloat a) { glUniform1f(l, a); }
F(void, um)(JNIEnv *j, jclass c, jint l, jfloatArray a) { jfloat *p = (*j)->GetFloatArrayElements(j, a, 0); glUniformMatrix4fv(l, 1, 0, p); (*j)->ReleaseFloatArrayElements(j, a, p, JNI_ABORT); }
F(jint, buf)(JNIEnv *j, jclass c, jint b, jfloatArray a, jint n) {
  GLuint x = b; if (b < 0) glGenBuffers(1, &x); glBindBuffer(GL_ARRAY_BUFFER, x);
  jfloat *p = (*j)->GetFloatArrayElements(j, a, 0); glBufferData(GL_ARRAY_BUFFER, n * 4L, p, GL_DYNAMIC_DRAW); (*j)->ReleaseFloatArrayElements(j, a, p, JNI_ABORT); return x; }
F(void, del)(JNIEnv *j, jclass c, jint b) { GLuint x = b; glDeleteBuffers(1, &x); }
F(void, bindB)(JNIEnv *j, jclass c, jint b, jintArray s) {
  glBindBuffer(GL_ARRAY_BUFFER, b); int n = (*j)->GetArrayLength(j, s); jint *p = (*j)->GetIntArrayElements(j, s, 0); int st = 0, o = 0;
  for (int i = 0; i < n; i++) st += p[i] * 4;
  for (int i = 0; i < 6; i++) if (i < n) { glEnableVertexAttribArray(i); glVertexAttribPointer(i, p[i], GL_FLOAT, 0, st, (void *)(long)o); o += p[i] * 4; } else glDisableVertexAttribArray(i);
  (*j)->ReleaseIntArrayElements(j, s, p, JNI_ABORT); }
F(void, tris)(JNIEnv *j, jclass c, jint f, jint n) { glDrawArrays(GL_TRIANGLES, f, n); check("draw"); }
F(jint, tex)(JNIEnv *j, jclass c, jint w, jint h, jbyteArray a, jboolean m, jboolean col) {
  GLenum fm = col ? GL_RGBA : GL_ALPHA;
  GLuint t; glGenTextures(1, &t); glBindTexture(GL_TEXTURE_2D, t); glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
  jbyte *p = (*j)->GetByteArrayElements(j, a, 0); glTexImage2D(GL_TEXTURE_2D, 0, fm, w, h, 0, fm, GL_UNSIGNED_BYTE, p); (*j)->ReleaseByteArrayElements(j, a, p, JNI_ABORT);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, m ? GL_LINEAR_MIPMAP_LINEAR : GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, m ? GL_REPEAT : GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, m ? GL_REPEAT : GL_CLAMP_TO_EDGE); if (m) glGenerateMipmap(GL_TEXTURE_2D); return t; }
F(void, bindT)(JNIEnv *j, jclass c, jint t) { glBindTexture(GL_TEXTURE_2D, t); }
F(void, view)(JNIEnv *j, jclass c, jint w, jint h) { glViewport(0, 0, w, h); }
F(void, clr)(JNIEnv *j, jclass c, jfloat r, jfloat g, jfloat b) { glDepthMask(1); glStencilMask(255); glClearColor(r, g, b, 1); glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT | GL_STENCIL_BUFFER_BIT); }
F(void, dep)(JNIEnv *j, jclass c, jboolean t, jboolean w) { if (t) glEnable(GL_DEPTH_TEST); else glDisable(GL_DEPTH_TEST); glDepthFunc(GL_LEQUAL); glDepthMask(w); }
F(void, cul)(JNIEnv *j, jclass c, jboolean o) { if (o) glEnable(GL_CULL_FACE); else glDisable(GL_CULL_FACE); }
F(void, bln)(JNIEnv *j, jclass c, jint m) { if (m == 2) { glDisable(GL_BLEND); return; } glEnable(GL_BLEND); glBlendFuncSeparate(GL_SRC_ALPHA, m == 1 ? GL_ONE : GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ONE); }
F(void, ste)(JNIEnv *j, jclass c, jint m) { if (!m) { glDisable(GL_STENCIL_TEST); return; } glEnable(GL_STENCIL_TEST); glStencilFunc(GL_EQUAL, 0, 255); glStencilOp(GL_KEEP, GL_KEEP, GL_INCR); }
F(jint, idx)(JNIEnv *j, jclass c, jshortArray a, jint n) { GLuint x; glGenBuffers(1, &x); glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, x);
  jshort *p = (*j)->GetShortArrayElements(j, a, 0); glBufferData(GL_ELEMENT_ARRAY_BUFFER, n * 2L, p, GL_STATIC_DRAW); (*j)->ReleaseShortArrayElements(j, a, p, JNI_ABORT); return x; }
F(void, drawI)(JNIEnv *j, jclass c, jint b, jint f, jint n) { glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, b); glDrawElements(GL_TRIANGLES, n, GL_UNSIGNED_SHORT, (void *)(f * 2L)); check("drawI"); }
F(void, slot)(JNIEnv *j, jclass c, jint s, jint t) { glActiveTexture(GL_TEXTURE0 + s); glBindTexture(GL_TEXTURE_2D, t); glActiveTexture(GL_TEXTURE0); }
F(void, samp)(JNIEnv *j, jclass c, jint l, jint s) { glUniform1i(l, s); }
F(void, targ)(JNIEnv *j, jclass c, jint w, jint h, jboolean dp, jintArray o) { GLuint t, f, rb; glGenTextures(1, &t); glBindTexture(GL_TEXTURE_2D, t); glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, 0);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
  glGenFramebuffers(1, &f); glBindFramebuffer(GL_FRAMEBUFFER, f); glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, t, 0);
  if (dp) { glGenRenderbuffers(1, &rb); glBindRenderbuffer(GL_RENDERBUFFER, rb); glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH_COMPONENT16, w, h); glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, rb); }
  check("target"); glBindFramebuffer(GL_FRAMEBUFFER, fbo);
  jint r[2] = {f, t}; (*j)->SetIntArrayRegion(j, o, 0, 2, r); }
F(void, bindF)(JNIEnv *j, jclass c, jint f) { glBindFramebuffer(GL_FRAMEBUFFER, f < 0 ? fbo : f); }
F(void, clr4)(JNIEnv *j, jclass c, jfloat r, jfloat g, jfloat b, jfloat a) { glClearColor(r, g, b, a); glClear(GL_COLOR_BUFFER_BIT); }
F(void, clrD)(JNIEnv *j, jclass c) { glDepthMask(1); glClear(GL_DEPTH_BUFFER_BIT); }
F(void, clrS)(JNIEnv *j, jclass c) { glStencilMask(255); glClear(GL_STENCIL_BUFFER_BIT); }
F(void, view4)(JNIEnv *j, jclass c, jint x, jint y, jint w, jint h) { glViewport(x, y, w, h); }
F(jint, empty)(JNIEnv *j, jclass c, jint w, jint h) { GLuint t; glGenTextures(1, &t); glBindTexture(GL_TEXTURE_2D, t); glTexImage2D(GL_TEXTURE_2D, 0, GL_RGB, w, h, 0, GL_RGB, GL_UNSIGNED_BYTE, 0);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE); return t; }
F(void, grab)(JNIEnv *j, jclass c, jint t, jint w, jint h) { glBindFramebuffer(GL_READ_FRAMEBUFFER, fbo); glBindFramebuffer(GL_DRAW_FRAMEBUFFER, resolve);
  glBlitFramebuffer(0, 0, W, H, 0, 0, W, H, GL_COLOR_BUFFER_BIT, GL_NEAREST); glBindFramebuffer(GL_READ_FRAMEBUFFER, resolve);
  glBindTexture(GL_TEXTURE_2D, t); glCopyTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, 0, 0, w, h); glBindFramebuffer(GL_FRAMEBUFFER, fbo); check("grab"); }
F(void, delT)(JNIEnv *j, jclass c, jint t) { GLuint x = t; glDeleteTextures(1, &x); }
