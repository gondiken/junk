// Offscreen OpenGL ES 3 for desktop checks: EGL surfaceless context, multisampled framebuffer, JNI entry points.
#include <EGL/egl.h>
#include <EGL/eglext.h>
#include <GLES3/gl3.h>
#include <jni.h>
#include <stdio.h>
#include <stdlib.h>
#define F(r, n) JNIEXPORT r JNICALL Java_knot_desktop_DesktopGl_##n
#define FA(a) (*j)->GetFloatArrayElements(j, a, 0)
#define FR(a, p) (*j)->ReleaseFloatArrayElements(j, a, p, JNI_ABORT)
static GLuint fbo, resolve;
static int W, H;
static void check(const char *w) { GLenum e = glGetError(); if (e) { fprintf(stderr, "GL error %x in %s\n", e, w); exit(3); } }
F(void, init)(JNIEnv *j, jclass c, jint w, jint h) {
  PFNEGLGETPLATFORMDISPLAYEXTPROC gp = (void *)eglGetProcAddress("eglGetPlatformDisplayEXT");
  EGLDisplay d = gp(EGL_PLATFORM_SURFACELESS_MESA, EGL_DEFAULT_DISPLAY, NULL);
  if (!eglInitialize(d, NULL, NULL)) { fprintf(stderr, "no EGL\n"); exit(2); }
  eglBindAPI(EGL_OPENGL_ES_API);
  EGLint ca[] = {EGL_RENDERABLE_TYPE, EGL_OPENGL_ES3_BIT, EGL_SURFACE_TYPE, 0, EGL_NONE}; EGLConfig cf; EGLint n;
  eglChooseConfig(d, ca, &cf, 1, &n);
  EGLint xa[] = {EGL_CONTEXT_CLIENT_VERSION, 3, EGL_NONE};
  EGLContext x = eglCreateContext(d, cf, EGL_NO_CONTEXT, xa);
  eglMakeCurrent(d, EGL_NO_SURFACE, EGL_NO_SURFACE, x);
  W = w; H = h;
  GLuint r[3];
  glGenFramebuffers(1, &fbo); glBindFramebuffer(GL_FRAMEBUFFER, fbo); glGenRenderbuffers(3, r);
  glBindRenderbuffer(GL_RENDERBUFFER, r[0]); glRenderbufferStorageMultisample(GL_RENDERBUFFER, 4, GL_RGBA8, w, h);
  glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_RENDERBUFFER, r[0]);
  glBindRenderbuffer(GL_RENDERBUFFER, r[1]); glRenderbufferStorageMultisample(GL_RENDERBUFFER, 4, GL_DEPTH_COMPONENT24, w, h);
  glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, r[1]);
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
F(void, u4)(JNIEnv *j, jclass c, jint l, jint n, jfloatArray a) { jfloat *p = FA(a); glUniform4fv(l, n, p); FR(a, p); }
F(void, u1)(JNIEnv *j, jclass c, jint l, jfloat a) { glUniform1f(l, a); }
F(void, u1i)(JNIEnv *j, jclass c, jint l, jint u) { glUniform1i(l, u); }
F(void, um)(JNIEnv *j, jclass c, jint l, jfloatArray a) { jfloat *p = FA(a); glUniformMatrix4fv(l, 1, 0, p); FR(a, p); }
static struct { GLuint va, vb, ib; } M[4096];
static int mn;
F(jint, meshN)(JNIEnv *j, jclass c, jfloatArray a, jint n, jintArray s, jintArray ix) {
  int m = 0; while (m < mn && M[m].va) m++; if (m == mn) mn++;
  if (m >= 4096) { fprintf(stderr, "too many meshes\n"); exit(5); }
  glGenVertexArrays(1, &M[m].va); glBindVertexArray(M[m].va); glGenBuffers(1, &M[m].vb); glBindBuffer(GL_ARRAY_BUFFER, M[m].vb);
  jfloat *p = FA(a); glBufferData(GL_ARRAY_BUFFER, n * 4L, p, GL_DYNAMIC_DRAW); FR(a, p);
  int k = (*j)->GetArrayLength(j, s), st = 0, o = 0; jint *q = (*j)->GetIntArrayElements(j, s, 0);
  for (int i = 0; i < k; i++) st += q[i] * 4;
  for (int i = 0; i < k; i++) { glEnableVertexAttribArray(i); glVertexAttribPointer(i, q[i], GL_FLOAT, 0, st, (void *)(long)o); o += q[i] * 4; }
  (*j)->ReleaseIntArrayElements(j, s, q, JNI_ABORT); M[m].ib = 0;
  if (ix) { glGenBuffers(1, &M[m].ib); glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, M[m].ib); jint *e = (*j)->GetIntArrayElements(j, ix, 0);
    glBufferData(GL_ELEMENT_ARRAY_BUFFER, (*j)->GetArrayLength(j, ix) * 4L, e, GL_STATIC_DRAW); (*j)->ReleaseIntArrayElements(j, ix, e, JNI_ABORT); }
  glBindVertexArray(0); check("mesh"); return m; }
F(void, updN)(JNIEnv *j, jclass c, jint m, jfloatArray a, jint n) { glBindBuffer(GL_ARRAY_BUFFER, M[m].vb); jfloat *p = FA(a); glBufferData(GL_ARRAY_BUFFER, n * 4L, p, GL_DYNAMIC_DRAW); FR(a, p); }
F(void, drawN)(JNIEnv *j, jclass c, jint m, jint f, jint n) { glBindVertexArray(M[m].va); if (M[m].ib) glDrawElements(GL_TRIANGLES, n, GL_UNSIGNED_INT, (void *)(f * 4L)); else glDrawArrays(GL_TRIANGLES, f, n); check("draw"); }
F(void, delM)(JNIEnv *j, jclass c, jint m) { glDeleteVertexArrays(1, &M[m].va); glDeleteBuffers(1, &M[m].vb); if (M[m].ib) glDeleteBuffers(1, &M[m].ib); M[m].va = 0; }
F(jint, stackN)(JNIEnv *j, jclass c, jint n, jint l) { GLuint t; glGenTextures(1, &t); glBindTexture(GL_TEXTURE_2D_ARRAY, t); int lv = 1; while (n >> lv) lv++;
  glTexStorage3D(GL_TEXTURE_2D_ARRAY, lv, GL_RGB8, n, n, l); glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR); check("stack"); return t; }
F(void, layerN)(JNIEnv *j, jclass c, jint t, jint l, jint n, jbyteArray a) { glBindTexture(GL_TEXTURE_2D_ARRAY, t); glPixelStorei(GL_UNPACK_ALIGNMENT, 1); jbyte *p = (*j)->GetByteArrayElements(j, a, 0);
  glTexSubImage3D(GL_TEXTURE_2D_ARRAY, 0, 0, 0, l, n, n, 1, GL_RGB, GL_UNSIGNED_BYTE, p); (*j)->ReleaseByteArrayElements(j, a, p, JNI_ABORT); glGenerateMipmap(GL_TEXTURE_2D_ARRAY); check("layer"); }
F(jint, texN)(JNIEnv *j, jclass c, jint w, jint h, jint ch, jbyteArray a, jboolean mip) {
  GLuint t; glGenTextures(1, &t); glBindTexture(GL_TEXTURE_2D, t); glPixelStorei(GL_UNPACK_ALIGNMENT, 1); jbyte *p = (*j)->GetByteArrayElements(j, a, 0);
  glTexImage2D(GL_TEXTURE_2D, 0, ch == 1 ? GL_R8 : ch == 3 ? GL_RGB8 : GL_RGBA8, w, h, 0, ch == 1 ? GL_RED : ch == 3 ? GL_RGB : GL_RGBA, GL_UNSIGNED_BYTE, p); (*j)->ReleaseByteArrayElements(j, a, p, JNI_ABORT);
  if (mip) glGenerateMipmap(GL_TEXTURE_2D);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, mip ? GL_LINEAR_MIPMAP_LINEAR : GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE); check("texture"); return t; }
F(jint, fieldN)(JNIEnv *j, jclass c, jint w, jint h, jfloatArray a) {
  GLuint t; glGenTextures(1, &t); glBindTexture(GL_TEXTURE_2D, t); jfloat *p = (*j)->GetFloatArrayElements(j, a, 0);
  glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA16F, w, h, 0, GL_RGBA, GL_FLOAT, p); (*j)->ReleaseFloatArrayElements(j, a, p, JNI_ABORT);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE); check("field"); return t; }
F(void, delT)(JNIEnv *j, jclass c, jint t) { GLuint x = t; glDeleteTextures(1, &x); }
F(void, bindN)(JNIEnv *j, jclass c, jint u, jint t, jboolean s) { glActiveTexture(GL_TEXTURE0 + u); glBindTexture(s ? GL_TEXTURE_2D_ARRAY : GL_TEXTURE_2D, t); glActiveTexture(GL_TEXTURE0); }
static GLuint sf;
F(jint, shMap)(JNIEnv *j, jclass c, jint n) {
  GLuint t; glGenTextures(1, &t); glBindTexture(GL_TEXTURE_2D, t); glTexStorage2D(GL_TEXTURE_2D, 1, GL_DEPTH_COMPONENT24, n, n);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_MODE, GL_COMPARE_REF_TO_TEXTURE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_FUNC, GL_LEQUAL);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
  if (!sf) glGenFramebuffers(1, &sf); check("shadow map"); return t; }
F(void, shBeg)(JNIEnv *j, jclass c, jint t, jint n) { glBindFramebuffer(GL_FRAMEBUFFER, sf); glFramebufferTexture2D(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_TEXTURE_2D, t, 0);
  GLenum no = GL_NONE; glDrawBuffers(1, &no); glReadBuffer(GL_NONE); glViewport(0, 0, n, n); glDepthMask(1); glEnable(GL_DEPTH_TEST); glClear(GL_DEPTH_BUFFER_BIT); glEnable(GL_POLYGON_OFFSET_FILL); glPolygonOffset(2, 4); check("shadow"); }
F(void, shEnd)(JNIEnv *j, jclass c) { glDisable(GL_POLYGON_OFFSET_FILL); glBindFramebuffer(GL_FRAMEBUFFER, fbo); }
F(void, view)(JNIEnv *j, jclass c, jint x, jint y, jint w, jint h) { glViewport(x, y, w, h); }
F(void, clipN)(JNIEnv *j, jclass c, jint x, jint y, jint w, jint h) { if (w > 0) { glEnable(GL_SCISSOR_TEST); glScissor(x, y, w, h); } else glDisable(GL_SCISSOR_TEST); }
F(void, clrD)(JNIEnv *j, jclass c) { glDepthMask(1); glClear(GL_DEPTH_BUFFER_BIT); }
F(void, clr)(JNIEnv *j, jclass c, jfloat r, jfloat g, jfloat b) { glDepthMask(1); glClearColor(r, g, b, 1); glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT); }
F(void, dep)(JNIEnv *j, jclass c, jboolean t, jboolean w) { if (t) glEnable(GL_DEPTH_TEST); else glDisable(GL_DEPTH_TEST); glDepthFunc(GL_LEQUAL); glDepthMask(w); }
F(void, cul)(JNIEnv *j, jclass c, jboolean o) { if (o) glEnable(GL_CULL_FACE); else glDisable(GL_CULL_FACE); }
F(void, bln)(JNIEnv *j, jclass c, jint m) { if (m == 2) { glDisable(GL_BLEND); return; } glEnable(GL_BLEND); glBlendFuncSeparate(GL_SRC_ALPHA, m == 1 ? GL_ONE : GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ONE); }
