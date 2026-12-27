// Offscreen OpenGL ES 2 for desktop checks: EGL surfaceless context, multisampled framebuffer, JNI entry points.
#include <EGL/egl.h>
#include <EGL/eglext.h>
#include <GLES3/gl3.h>
#include <jni.h>
#include <stdio.h>
#include <stdlib.h>
#define F(r, n) JNIEXPORT r JNICALL Java_chalk_desktop_DesktopGl_##n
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
  if (!ok) { char b[4000]; glGetShaderInfoLog(x, 4000, 0, b); fprintf(stderr, "shader: %s\n%.300s\n", b, s); exit(4); } return x; }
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
  for (int i = 0; i < 4; i++) if (i < n) { glEnableVertexAttribArray(i); glVertexAttribPointer(i, p[i], GL_FLOAT, 0, st, (void *)(long)o); o += p[i] * 4; } else glDisableVertexAttribArray(i);
  (*j)->ReleaseIntArrayElements(j, s, p, JNI_ABORT); }
F(void, tris)(JNIEnv *j, jclass c, jint f, jint n) { glDrawArrays(GL_TRIANGLES, f, n); check("draw"); }
F(jint, ibuf)(JNIEnv *j, jclass c, jint b, jshortArray a, jint n) {
  GLuint x = b; if (b < 0) glGenBuffers(1, &x); glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, x);
  jshort *p = (*j)->GetShortArrayElements(j, a, 0); glBufferData(GL_ELEMENT_ARRAY_BUFFER, n * 2L, p, GL_DYNAMIC_DRAW); (*j)->ReleaseShortArrayElements(j, a, p, JNI_ABORT); return x; }
F(void, itris)(JNIEnv *j, jclass c, jint b, jint n) { glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, b); glDrawElements(GL_TRIANGLES, n, GL_UNSIGNED_SHORT, 0); check("draw places"); }
F(jint, tex)(JNIEnv *j, jclass c, jint w, jint h, jbyteArray a) {
  GLuint t; glGenTextures(1, &t); glBindTexture(GL_TEXTURE_2D, t); glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
  jbyte *p = (*j)->GetByteArrayElements(j, a, 0); glTexImage2D(GL_TEXTURE_2D, 0, GL_ALPHA, w, h, 0, GL_ALPHA, GL_UNSIGNED_BYTE, p); (*j)->ReleaseByteArrayElements(j, a, p, JNI_ABORT);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE); return t; }
F(void, bindT)(JNIEnv *j, jclass c, jint u, jint t) { glActiveTexture(GL_TEXTURE0 + u); glBindTexture(GL_TEXTURE_2D, t); }
F(void, samp)(JNIEnv *j, jclass c, jint l, jint u) { glUniform1i(l, u); }
static void filt(GLint a, GLint b, GLint w) { glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, a); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, b);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, w); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, w); }
F(jint, texc)(JNIEnv *j, jclass c, jint w, jint h, jbyteArray a, jboolean r) {
  GLuint t; glGenTextures(1, &t); glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, t); glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
  jbyte *p = (*j)->GetByteArrayElements(j, a, 0); glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, p); (*j)->ReleaseByteArrayElements(j, a, p, JNI_ABORT);
  glGenerateMipmap(GL_TEXTURE_2D); filt(GL_LINEAR_MIPMAP_LINEAR, GL_LINEAR, r ? GL_REPEAT : GL_CLAMP_TO_EDGE); check("texture"); return t; }
F(void, targ)(JNIEnv *j, jclass c, jint w, jint h, jboolean s, jintArray o) {
  GLuint v[2], r; glGenTextures(1, &v[1]); glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, v[1]); glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, 0);
  filt(s ? GL_LINEAR : GL_NEAREST, s ? GL_LINEAR : GL_NEAREST, GL_CLAMP_TO_EDGE);
  glGenRenderbuffers(1, &r); glBindRenderbuffer(GL_RENDERBUFFER, r); glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH_COMPONENT16, w, h);
  glGenFramebuffers(1, &v[0]); glBindFramebuffer(GL_FRAMEBUFFER, v[0]); glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, v[1], 0);
  glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, r); glBindFramebuffer(GL_FRAMEBUFFER, fbo); (*j)->SetIntArrayRegion(j, o, 0, 2, (jint *)v); check("target"); }
F(void, intoT)(JNIEnv *j, jclass c, jint t) { glBindFramebuffer(GL_FRAMEBUFFER, t < 0 ? fbo : t); }
F(void, clr4)(JNIEnv *j, jclass c, jfloat r, jfloat g, jfloat b, jfloat a) { glDepthMask(1); glClearColor(r, g, b, a); glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT); }
F(void, readT)(JNIEnv *j, jclass c, jint t, jint n, jbyteArray o) { glBindFramebuffer(GL_FRAMEBUFFER, t); glPixelStorei(GL_PACK_ALIGNMENT, 1);
  jbyte *p = (*j)->GetByteArrayElements(j, o, 0); glReadPixels(0, 0, n, n, GL_RGBA, GL_UNSIGNED_BYTE, p); (*j)->ReleaseByteArrayElements(j, o, p, 0); glBindFramebuffer(GL_FRAMEBUFFER, fbo); }
F(void, view)(JNIEnv *j, jclass c, jint x, jint y, jint w, jint h) { glViewport(x, y, w, h); }
F(void, clr)(JNIEnv *j, jclass c, jfloat r, jfloat g, jfloat b) { glDepthMask(1); glStencilMask(255); glClearColor(r, g, b, 1); glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT | GL_STENCIL_BUFFER_BIT); }
F(void, dep)(JNIEnv *j, jclass c, jboolean t, jboolean w) { if (t) glEnable(GL_DEPTH_TEST); else glDisable(GL_DEPTH_TEST); glDepthFunc(GL_LEQUAL); glDepthMask(w); }
F(void, cul)(JNIEnv *j, jclass c, jboolean o) { if (o) glEnable(GL_CULL_FACE); else glDisable(GL_CULL_FACE); }
F(void, fro)(JNIEnv *j, jclass c, jboolean u) { glFrontFace(u ? GL_CCW : GL_CW); }
F(void, bln)(JNIEnv *j, jclass c, jint m) { if (m == 2) { glDisable(GL_BLEND); return; } glEnable(GL_BLEND); if (m == 3) glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_ALPHA); else if (m == 4) glBlendFunc(GL_ZERO, GL_ONE_MINUS_SRC_ALPHA); else glBlendFuncSeparate(GL_SRC_ALPHA, m == 1 ? GL_ONE : GL_ONE_MINUS_SRC_ALPHA, GL_ONE, m == 1 ? GL_ONE : GL_ONE_MINUS_SRC_ALPHA); }
F(void, ste)(JNIEnv *j, jclass c, jint m) { if (!m) { glDisable(GL_STENCIL_TEST); return; } glEnable(GL_STENCIL_TEST); glStencilFunc(GL_EQUAL, 0, 255); glStencilOp(GL_KEEP, GL_KEEP, GL_INCR); }
F(void, delT)(JNIEnv *j, jclass c, jint t) { GLuint x = t; glDeleteTextures(1, &x); }
F(jint, liveT)(JNIEnv *j, jclass c, jint t, jint w, jint h, jbyteArray a) {
  GLuint x = t; jbyte *p = (*j)->GetByteArrayElements(j, a, 0); glActiveTexture(GL_TEXTURE0); glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
  if (t < 0) { glGenTextures(1, &x); glBindTexture(GL_TEXTURE_2D, x); glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, p); filt(GL_LINEAR, GL_LINEAR, GL_CLAMP_TO_EDGE); }
  else { glBindTexture(GL_TEXTURE_2D, x); glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, w, h, GL_RGBA, GL_UNSIGNED_BYTE, p); }
  (*j)->ReleaseByteArrayElements(j, a, p, JNI_ABORT); check("live"); return x; }
