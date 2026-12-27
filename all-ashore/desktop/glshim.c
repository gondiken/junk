// Offscreen OpenGL ES 3 for desktop checks: EGL without a surface, a multisampled framebuffer, and JNI entry points.
#include <EGL/egl.h>
#include <EGL/eglext.h>
#include <GLES3/gl3.h>
#include <jni.h>
#include <stdio.h>
#include <stdlib.h>
#define F(r, n) JNIEXPORT r JNICALL Java_ashore_desktop_DesktopGl_##n
#define ENV JNIEnv *j, jclass c
static GLuint fbo, resolve; static int W, H;
static void check(const char *w) { GLenum e = glGetError(); if (e) { fprintf(stderr, "GL error %x in %s\n", e, w); exit(3); } }
F(void, init)(ENV, jint w, jint h) {
  PFNEGLGETPLATFORMDISPLAYEXTPROC gp = (void *)eglGetProcAddress("eglGetPlatformDisplayEXT"); EGLDisplay d = gp(EGL_PLATFORM_SURFACELESS_MESA, EGL_DEFAULT_DISPLAY, NULL);
  if (!eglInitialize(d, NULL, NULL)) { fprintf(stderr, "no EGL\n"); exit(2); }
  eglBindAPI(EGL_OPENGL_ES_API); EGLint ca[] = {EGL_RENDERABLE_TYPE, EGL_OPENGL_ES3_BIT, EGL_SURFACE_TYPE, 0, EGL_NONE}; EGLConfig cf; EGLint n; eglChooseConfig(d, ca, &cf, 1, &n);
  EGLint xa[] = {EGL_CONTEXT_CLIENT_VERSION, 3, EGL_NONE}; EGLContext x = eglCreateContext(d, cf, EGL_NO_CONTEXT, xa); eglMakeCurrent(d, EGL_NO_SURFACE, EGL_NO_SURFACE, x);
  W = w; H = h; GLuint r[3]; int s = getenv("SMOOTH") ? atoi(getenv("SMOOTH")) : 0;
  glGenFramebuffers(1, &fbo); glBindFramebuffer(GL_FRAMEBUFFER, fbo); glGenRenderbuffers(3, r);
  glBindRenderbuffer(GL_RENDERBUFFER, r[0]); glRenderbufferStorageMultisample(GL_RENDERBUFFER, s, GL_RGBA8, w, h); glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_RENDERBUFFER, r[0]);
  glBindRenderbuffer(GL_RENDERBUFFER, r[1]); glRenderbufferStorageMultisample(GL_RENDERBUFFER, s, GL_DEPTH_COMPONENT24, w, h); glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, r[1]);
  glGenFramebuffers(1, &resolve); glBindFramebuffer(GL_FRAMEBUFFER, resolve); glBindRenderbuffer(GL_RENDERBUFFER, r[2]); glRenderbufferStorage(GL_RENDERBUFFER, GL_RGBA8, w, h);
  glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_RENDERBUFFER, r[2]); glBindFramebuffer(GL_FRAMEBUFFER, fbo); check("init"); }
F(void, read)(ENV, jbyteArray o) {
  glBindFramebuffer(GL_DRAW_FRAMEBUFFER, resolve); glBlitFramebuffer(0, 0, W, H, 0, 0, W, H, GL_COLOR_BUFFER_BIT, GL_NEAREST); glBindFramebuffer(GL_READ_FRAMEBUFFER, resolve); glPixelStorei(GL_PACK_ALIGNMENT, 1);
  jbyte *p = (*j)->GetByteArrayElements(j, o, 0); glReadPixels(0, 0, W, H, GL_RGBA, GL_UNSIGNED_BYTE, p); (*j)->ReleaseByteArrayElements(j, o, p, 0); glBindFramebuffer(GL_FRAMEBUFFER, fbo); check("read"); }
static GLuint sh(GLenum t, const char *s) { GLuint x = glCreateShader(t); glShaderSource(x, 1, &s, 0); glCompileShader(x); GLint ok; glGetShaderiv(x, GL_COMPILE_STATUS, &ok);
  if (!ok) { char b[4000]; glGetShaderInfoLog(x, 4000, 0, b); fprintf(stderr, "shader: %s\n%.9000s\n", b, s); exit(4); } return x; }
F(jint, prog)(ENV, jstring v, jstring f, jobjectArray a) {
  const char *vs = (*j)->GetStringUTFChars(j, v, 0), *fs = (*j)->GetStringUTFChars(j, f, 0); GLuint p = glCreateProgram(); glAttachShader(p, sh(GL_VERTEX_SHADER, vs)); glAttachShader(p, sh(GL_FRAGMENT_SHADER, fs));
  int n = (*j)->GetArrayLength(j, a); for (int i = 0; i < n; i++) glBindAttribLocation(p, i, (*j)->GetStringUTFChars(j, (*j)->GetObjectArrayElement(j, a, i), 0));
  glLinkProgram(p); GLint ok; glGetProgramiv(p, GL_LINK_STATUS, &ok); if (!ok) { char b[4000]; glGetProgramInfoLog(p, 4000, 0, b); fprintf(stderr, "link: %s\n", b); exit(4); } return p; }
F(jint, uni)(ENV, jint p, jstring s) { return glGetUniformLocation(p, (*j)->GetStringUTFChars(j, s, 0)); }
F(void, useP)(ENV, jint p) { glUseProgram(p); }
F(void, u4)(ENV, jint l, jint n, jfloatArray a) { jfloat *p = (*j)->GetFloatArrayElements(j, a, 0); glUniform4fv(l, n, p); (*j)->ReleaseFloatArrayElements(j, a, p, JNI_ABORT); }
F(void, u1)(ENV, jint l, jfloat a) { glUniform1f(l, a); }
F(void, um)(ENV, jint l, jfloatArray a) { jfloat *p = (*j)->GetFloatArrayElements(j, a, 0); glUniformMatrix4fv(l, 1, 0, p); (*j)->ReleaseFloatArrayElements(j, a, p, JNI_ABORT); }
F(void, samp)(ENV, jint l, jint u) { glUniform1i(l, u); }
F(jint, buf)(ENV, jint b, jfloatArray a, jint n) { GLuint x = b; if (b < 0) glGenBuffers(1, &x); glBindBuffer(GL_ARRAY_BUFFER, x);
  jfloat *p = (*j)->GetPrimitiveArrayCritical(j, a, 0); glBufferData(GL_ARRAY_BUFFER, n * 4L, p, GL_DYNAMIC_DRAW); (*j)->ReleasePrimitiveArrayCritical(j, a, p, JNI_ABORT); return x; }
F(void, pat)(ENV, jint b, jfloatArray a, jint n) { glBindBuffer(GL_ARRAY_BUFFER, b); jfloat *p = (*j)->GetPrimitiveArrayCritical(j, a, 0); glBufferSubData(GL_ARRAY_BUFFER, 0, n * 4L, p); (*j)->ReleasePrimitiveArrayCritical(j, a, p, JNI_ABORT); }
F(jint, ibuf)(ENV, jshortArray a, jint n) { GLuint x; glGenBuffers(1, &x); glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, x);
  jshort *p = (*j)->GetShortArrayElements(j, a, 0); glBufferData(GL_ELEMENT_ARRAY_BUFFER, n * 2L, p, GL_STATIC_DRAW); (*j)->ReleaseShortArrayElements(j, a, p, JNI_ABORT); return x; }
F(void, del)(ENV, jint b) { GLuint x = b; glDeleteBuffers(1, &x); }
F(void, bindB)(ENV, jint b, jintArray s, jint row, jboolean per) {
  glBindBuffer(GL_ARRAY_BUFFER, b); int n = (*j)->GetArrayLength(j, s); jint *p = (*j)->GetIntArrayElements(j, s, 0); int st = 0; for (int i = 0; i < n; i++) st += p[i] * 4; long o = (long)row * st;
  for (int i = 0; i < 10; i++) if (i < n) { glEnableVertexAttribArray(i); glVertexAttribPointer(i, p[i], GL_FLOAT, 0, st, (void *)o); glVertexAttribDivisor(i, per ? 1 : 0); o += p[i] * 4; } else glDisableVertexAttribArray(i);
  (*j)->ReleaseIntArrayElements(j, s, p, JNI_ABORT); }
F(void, tris)(ENV, jint f, jint n) { glDrawArrays(GL_TRIANGLES, f, n); check("triangles"); }
F(void, itris)(ENV, jint b, jint f, jint n) { glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, b); glDrawElements(GL_TRIANGLES, n, GL_UNSIGNED_SHORT, (void *)(f * 2L)); check("places"); }
F(void, strip)(ENV, jint v, jint n) { glDrawArraysInstanced(GL_TRIANGLE_STRIP, 0, v, n); check("strips"); }
F(jint, tex)(ENV, jint w, jint h, jint ch, jbyteArray a, jboolean s) {
  GLuint t; glGenTextures(1, &t); glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, t); glPixelStorei(GL_UNPACK_ALIGNMENT, 1); GLenum in = ch == 1 ? GL_R8 : ch == 2 ? GL_RG8 : GL_RGBA8, fo = ch == 1 ? GL_RED : ch == 2 ? GL_RG : GL_RGBA;
  jbyte *p = (*j)->GetByteArrayElements(j, a, 0); glTexImage2D(GL_TEXTURE_2D, 0, in, w, h, 0, fo, GL_UNSIGNED_BYTE, p); (*j)->ReleaseByteArrayElements(j, a, p, JNI_ABORT);
  if (s) glGenerateMipmap(GL_TEXTURE_2D); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, s ? GL_LINEAR_MIPMAP_LINEAR : GL_NEAREST); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, s ? GL_LINEAR : GL_NEAREST);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE); check("texture"); return t; }
F(void, bindT)(ENV, jint u, jint t) { glActiveTexture(GL_TEXTURE0 + u); glBindTexture(GL_TEXTURE_2D, t); }
F(void, delT)(ENV, jint t) { GLuint x = t; glDeleteTextures(1, &x); }
F(void, dtarg)(ENV, jint n, jintArray o) {
  GLuint v[2]; glGenTextures(1, &v[1]); glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, v[1]); glTexImage2D(GL_TEXTURE_2D, 0, GL_DEPTH_COMPONENT24, n, n, 0, GL_DEPTH_COMPONENT, GL_UNSIGNED_INT, 0);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
  glGenFramebuffers(1, &v[0]); glBindFramebuffer(GL_FRAMEBUFFER, v[0]); glFramebufferTexture2D(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_TEXTURE_2D, v[1], 0); GLenum none = GL_NONE; glDrawBuffers(1, &none); glReadBuffer(GL_NONE);
  if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE) { fprintf(stderr, "depth target\n"); exit(5); } glBindFramebuffer(GL_FRAMEBUFFER, fbo); (*j)->SetIntArrayRegion(j, o, 0, 2, (jint *)v); check("target"); }
F(void, canv)(ENV, jint w, jint h, jintArray ka, jboolean dep, jintArray oa) {
  int n = (*j)->GetArrayLength(j, ka); jint k[8], o[10]; (*j)->GetIntArrayRegion(j, ka, 0, n, k); GLuint f; glGenFramebuffers(1, &f); glBindFramebuffer(GL_FRAMEBUFFER, f); o[0] = f; GLenum at[8]; glActiveTexture(GL_TEXTURE0);
  for (int i = 0; i <= n; i++) { int d = i == n; if (d && !dep) { o[n + 1] = 0; break; } GLuint t; glGenTextures(1, &t); glBindTexture(GL_TEXTURE_2D, t); int q = d ? 0 : k[i];
    if (d) glTexImage2D(GL_TEXTURE_2D, 0, GL_DEPTH_COMPONENT24, w, h, 0, GL_DEPTH_COMPONENT, GL_UNSIGNED_INT, 0); else if (q == 4) glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA32UI, w, h, 0, GL_RGBA_INTEGER, GL_UNSIGNED_INT, 0); else if (q == 3) glTexImage2D(GL_TEXTURE_2D, 0, GL_RGB10_A2, w, h, 0, GL_RGBA, GL_UNSIGNED_INT_2_10_10_10_REV, 0); else glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, 0);
    int s = !d && q >= 1 && q <= 3; if (q == 2 && !d) glGenerateMipmap(GL_TEXTURE_2D); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, q == 2 && !d ? GL_LINEAR_MIPMAP_LINEAR : s ? GL_LINEAR : GL_NEAREST); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, s ? GL_LINEAR : GL_NEAREST);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE); glFramebufferTexture2D(GL_FRAMEBUFFER, d ? GL_DEPTH_ATTACHMENT : GL_COLOR_ATTACHMENT0 + i, GL_TEXTURE_2D, t, 0); if (!d) at[i] = GL_COLOR_ATTACHMENT0 + i; o[i + 1] = t; }
  glDrawBuffers(n, at); if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE) { fprintf(stderr, "canvas\n"); exit(5); } glBindFramebuffer(GL_FRAMEBUFFER, fbo); (*j)->SetIntArrayRegion(j, oa, 0, n + 2, o); check("canvas"); }
F(void, fcanv)(ENV, jintArray a) { int n = (*j)->GetArrayLength(j, a); jint o[10]; (*j)->GetIntArrayRegion(j, a, 0, n, o); GLuint f = o[0]; glDeleteFramebuffers(1, &f); for (int i = 1; i < n; i++) if (o[i]) { GLuint t = o[i]; glDeleteTextures(1, &t); } }
F(void, mip)(ENV, jint t) { glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, t); glGenerateMipmap(GL_TEXTURE_2D); check("mips"); }
F(void, readT)(ENV, jint t, jint w, jint h, jbyteArray o) { glBindFramebuffer(GL_READ_FRAMEBUFFER, t); jbyte *p = (*j)->GetByteArrayElements(j, o, 0); glPixelStorei(GL_PACK_ALIGNMENT, 1); glReadPixels(0, 0, w, h, GL_RGBA, GL_UNSIGNED_BYTE, p); (*j)->ReleaseByteArrayElements(j, o, p, 0); glBindFramebuffer(GL_FRAMEBUFFER, fbo); check("readT"); }
F(void, intoT)(ENV, jint t) { glBindFramebuffer(GL_FRAMEBUFFER, t < 0 ? fbo : t); }
F(void, view)(ENV, jint w, jint h) { glViewport(0, 0, w, h); }
F(void, clr)(ENV, jfloat r, jfloat g, jfloat b) { glDepthMask(1); glClearColor(r, g, b, 1); glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT); }
F(void, dep)(ENV, jboolean t, jboolean w) { if (t || w) glEnable(GL_DEPTH_TEST); else glDisable(GL_DEPTH_TEST); glDepthFunc(t ? GL_LEQUAL : GL_ALWAYS); glDepthMask(w); }
F(void, bln)(ENV, jint m) { if (!m) { glDisable(GL_BLEND); return; } glEnable(GL_BLEND); glBlendFunc(GL_ONE, m == 2 ? GL_ONE : GL_ONE_MINUS_SRC_ALPHA); }
