// Offscreen OpenGL ES 3 for desktop checks: surfaceless EGL, a multisampled frame, JNI entry points.
#include <EGL/egl.h>
#include <EGL/eglext.h>
#include <GLES3/gl3.h>
#include <jni.h>
#include <stdio.h>
#include <stdlib.h>
#define F(r, n) JNIEXPORT r JNICALL Java_bone_desktop_DesktopGl_##n
#define A JNIEnv *j, jclass c
static GLuint fbo, resolve;
static int W, H;
static void check(const char *w) { GLenum e = glGetError(); if (e) { fprintf(stderr, "GL error %x in %s\n", e, w); exit(3); } }
F(void, init)(A, jint w, jint h) {
  PFNEGLGETPLATFORMDISPLAYEXTPROC gp = (void *)eglGetProcAddress("eglGetPlatformDisplayEXT");
  EGLDisplay d = gp(EGL_PLATFORM_SURFACELESS_MESA, EGL_DEFAULT_DISPLAY, NULL);
  if (!eglInitialize(d, NULL, NULL)) { fprintf(stderr, "no EGL\n"); exit(2); }
  eglBindAPI(EGL_OPENGL_ES_API);
  EGLint ca[] = {EGL_RENDERABLE_TYPE, EGL_OPENGL_ES3_BIT, EGL_SURFACE_TYPE, 0, EGL_NONE}; EGLConfig cf; EGLint n;
  eglChooseConfig(d, ca, &cf, 1, &n);
  EGLint xa[] = {EGL_CONTEXT_CLIENT_VERSION, 3, EGL_NONE};
  eglMakeCurrent(d, EGL_NO_SURFACE, EGL_NO_SURFACE, eglCreateContext(d, cf, EGL_NO_CONTEXT, xa));
  W = w; H = h; GLuint r[3];
  glGenFramebuffers(1, &fbo); glBindFramebuffer(GL_FRAMEBUFFER, fbo); glGenRenderbuffers(3, r);
  glBindRenderbuffer(GL_RENDERBUFFER, r[0]); glRenderbufferStorageMultisample(GL_RENDERBUFFER, 0, GL_RGBA8, w, h);
  glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_RENDERBUFFER, r[0]);
  glBindRenderbuffer(GL_RENDERBUFFER, r[1]); glRenderbufferStorageMultisample(GL_RENDERBUFFER, 0, GL_DEPTH24_STENCIL8, w, h);
  glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_STENCIL_ATTACHMENT, GL_RENDERBUFFER, r[1]);
  glGenFramebuffers(1, &resolve); glBindFramebuffer(GL_FRAMEBUFFER, resolve);
  glBindRenderbuffer(GL_RENDERBUFFER, r[2]); glRenderbufferStorage(GL_RENDERBUFFER, GL_RGBA8, w, h);
  glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_RENDERBUFFER, r[2]);
  glBindFramebuffer(GL_FRAMEBUFFER, fbo); check("init");
}
F(void, read)(A, jbyteArray o) {
  check("frame"); glBindFramebuffer(GL_DRAW_FRAMEBUFFER, resolve); glDisable(GL_SCISSOR_TEST);
  glBlitFramebuffer(0, 0, W, H, 0, 0, W, H, GL_COLOR_BUFFER_BIT, GL_NEAREST);
  glBindFramebuffer(GL_READ_FRAMEBUFFER, resolve); glPixelStorei(GL_PACK_ALIGNMENT, 1);
  jbyte *p = (*j)->GetByteArrayElements(j, o, 0); glReadPixels(0, 0, W, H, GL_RGBA, GL_UNSIGNED_BYTE, p);
  (*j)->ReleaseByteArrayElements(j, o, p, 0); glBindFramebuffer(GL_FRAMEBUFFER, fbo); check("read");
}
static GLuint sh(GLenum t, const char *s) {
  GLuint x = glCreateShader(t); glShaderSource(x, 1, &s, 0); glCompileShader(x); GLint ok; glGetShaderiv(x, GL_COMPILE_STATUS, &ok);
  if (!ok) { char b[4000]; glGetShaderInfoLog(x, 4000, 0, b); fprintf(stderr, "shader: %s\n%s\n", b, s); exit(4); } return x; }
F(jint, prog)(A, jstring v, jstring f, jobjectArray a) {
  GLuint p = glCreateProgram(); glAttachShader(p, sh(GL_VERTEX_SHADER, (*j)->GetStringUTFChars(j, v, 0)));
  glAttachShader(p, sh(GL_FRAGMENT_SHADER, (*j)->GetStringUTFChars(j, f, 0)));
  int n = (*j)->GetArrayLength(j, a);
  for (int i = 0; i < n; i++) glBindAttribLocation(p, i, (*j)->GetStringUTFChars(j, (*j)->GetObjectArrayElement(j, a, i), 0));
  glLinkProgram(p); GLint ok; glGetProgramiv(p, GL_LINK_STATUS, &ok);
  if (!ok) { char b[4000]; glGetProgramInfoLog(p, 4000, 0, b); fprintf(stderr, "link: %s\n", b); exit(4); } return p; }
F(jint, uni)(A, jint p, jstring s) { return glGetUniformLocation(p, (*j)->GetStringUTFChars(j, s, 0)); }
F(void, useP)(A, jint p) { glUseProgram(p); }
F(void, u1)(A, jint l, jfloat a) { glUniform1f(l, a); }
F(void, u4)(A, jint l, jint n, jfloatArray a) { jfloat *p = (*j)->GetFloatArrayElements(j, a, 0); glUniform4fv(l, n, p); (*j)->ReleaseFloatArrayElements(j, a, p, JNI_ABORT); }
F(void, um)(A, jint l, jfloatArray a) { jfloat *p = (*j)->GetFloatArrayElements(j, a, 0); glUniformMatrix4fv(l, 1, 0, p); (*j)->ReleaseFloatArrayElements(j, a, p, JNI_ABORT); }
F(void, ui)(A, jint l, jint u) { glUniform1i(l, u); }
F(jint, buf)(A, jint b, jfloatArray a, jint n) {
  GLuint x = b; if (b < 0) glGenBuffers(1, &x); glBindBuffer(GL_ARRAY_BUFFER, x);
  jfloat *p = (*j)->GetFloatArrayElements(j, a, 0); glBufferData(GL_ARRAY_BUFFER, n * 4L, p, GL_DYNAMIC_DRAW); (*j)->ReleaseFloatArrayElements(j, a, p, JNI_ABORT); return x; }
F(jint, ibuf)(A, jintArray a) { GLuint x; glGenBuffers(1, &x); glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, x); int n = (*j)->GetArrayLength(j, a);
  jint *p = (*j)->GetIntArrayElements(j, a, 0); glBufferData(GL_ELEMENT_ARRAY_BUFFER, n * 4L, p, GL_STATIC_DRAW); (*j)->ReleaseIntArrayElements(j, a, p, JNI_ABORT); return x; }
F(void, del)(A, jint b) { GLuint x = b; glDeleteBuffers(1, &x); }
F(void, bindB)(A, jint b, jint first, jintArray s, jboolean per) {
  glBindBuffer(GL_ARRAY_BUFFER, b); int n = (*j)->GetArrayLength(j, s); jint *p = (*j)->GetIntArrayElements(j, s, 0); int st = 0, o = 0;
  for (int i = 0; i < n; i++) st += p[i] * 4;
  for (int i = 0; i < n; i++) { glEnableVertexAttribArray(first + i); glVertexAttribPointer(first + i, p[i], GL_FLOAT, 0, st, (void *)(long)o); glVertexAttribDivisor(first + i, per ? 1 : 0); o += p[i] * 4; }
  (*j)->ReleaseIntArrayElements(j, s, p, JNI_ABORT); }
F(void, unb)(A, jint f) { for (int i = f; i < 10; i++) { glDisableVertexAttribArray(i); glVertexAttribDivisor(i, 0); } }
F(void, arr)(A, jint m, jint f, jint n) { glDrawArrays(m ? GL_TRIANGLE_STRIP : GL_TRIANGLES, f, n); check("draw"); }
F(void, idx)(A, jint b, jint n, jint k) { glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, b); if (k > 0) glDrawElementsInstanced(GL_TRIANGLES, n, GL_UNSIGNED_INT, 0, k); else glDrawElements(GL_TRIANGLES, n, GL_UNSIGNED_INT, 0); check("indexed"); }
F(jint, tex)(A, jint w, jint h, jint layers, jbyteArray a, jboolean rep, jboolean mips) {
  GLuint t; GLenum k = layers > 1 ? GL_TEXTURE_2D_ARRAY : GL_TEXTURE_2D; glGenTextures(1, &t); glActiveTexture(GL_TEXTURE7); glBindTexture(k, t); glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
  jbyte *p = (*j)->GetByteArrayElements(j, a, 0);
  if (layers > 1) glTexImage3D(k, 0, GL_RGBA8, w, h, layers, 0, GL_RGBA, GL_UNSIGNED_BYTE, p); else glTexImage2D(k, 0, GL_RGBA8, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, p);
  (*j)->ReleaseByteArrayElements(j, a, p, JNI_ABORT);
  if (mips) glGenerateMipmap(k);
  glTexParameteri(k, GL_TEXTURE_MIN_FILTER, mips ? GL_LINEAR_MIPMAP_LINEAR : GL_LINEAR); glTexParameteri(k, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
  glTexParameteri(k, GL_TEXTURE_WRAP_S, rep ? GL_REPEAT : GL_CLAMP_TO_EDGE); glTexParameteri(k, GL_TEXTURE_WRAP_T, rep ? GL_REPEAT : GL_CLAMP_TO_EDGE);
  if (mips) glTexParameterf(k, 0x84FE, 4.0f); glGetError(); glActiveTexture(GL_TEXTURE0); return t; }
F(void, pat)(A, jint t, jint y, jint w, jint h, jbyteArray a) {
  glActiveTexture(GL_TEXTURE7); glBindTexture(GL_TEXTURE_2D, t); glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
  jbyte *p = (*j)->GetByteArrayElements(j, a, 0); glTexSubImage2D(GL_TEXTURE_2D, 0, 0, y, w, h, GL_RGBA, GL_UNSIGNED_BYTE, p);
  (*j)->ReleaseByteArrayElements(j, a, p, JNI_ABORT); glActiveTexture(GL_TEXTURE0); check("patch"); }
F(void, bindT)(A, jint u, jint t, jboolean ar) { glActiveTexture(GL_TEXTURE0 + u); glBindTexture(ar ? GL_TEXTURE_2D_ARRAY : GL_TEXTURE_2D, t); glActiveTexture(GL_TEXTURE0); }
F(void, delT)(A, jint t) { GLuint x = t; glDeleteTextures(1, &x); }
F(void, tgt)(A, jint w, jint h, jintArray o) {
  GLuint f, t[2], d; glGenFramebuffers(1, &f); glBindFramebuffer(GL_FRAMEBUFFER, f); t[1] = 0; glGenTextures(1, t); glActiveTexture(GL_TEXTURE7);
  for (int i = 0; i < 1; i++) { glBindTexture(GL_TEXTURE_2D, t[i]); glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, 0);
    GLenum q = i ? GL_NEAREST : GL_LINEAR; glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, q); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, q);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
    glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0 + i, GL_TEXTURE_2D, t[i], 0); }
  glGenRenderbuffers(1, &d); glBindRenderbuffer(GL_RENDERBUFFER, d); glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH24_STENCIL8, w, h);
  glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_STENCIL_ATTACHMENT, GL_RENDERBUFFER, d);
  GLenum b[] = {GL_COLOR_ATTACHMENT0}; glDrawBuffers(1, b); check("target");
  if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE) { fprintf(stderr, "bad target\n"); exit(5); }
  jint r[] = {f, t[0], t[1], d}; (*j)->SetIntArrayRegion(j, o, 0, 4, r); glActiveTexture(GL_TEXTURE0); glBindFramebuffer(GL_FRAMEBUFFER, fbo); }
F(void, intoT)(A, jint f) { glBindFramebuffer(GL_FRAMEBUFFER, f < 0 ? fbo : f); }
F(void, view)(A, jint w, jint h) { glViewport(0, 0, w, h); }
F(void, clr)(A, jfloat r, jfloat g, jfloat b) { glDepthMask(1); glStencilMask(255); glClearColor(r, g, b, 1); glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT | GL_STENCIL_BUFFER_BIT); }
F(void, clrD)(A) { glDepthMask(1); glStencilMask(255); glClear(GL_DEPTH_BUFFER_BIT | GL_STENCIL_BUFFER_BIT); }
F(void, dep)(A, jboolean t, jboolean w) { if (t) glEnable(GL_DEPTH_TEST); else glDisable(GL_DEPTH_TEST); glDepthFunc(GL_LEQUAL); glDepthMask(w); }
F(void, ofs)(A, jfloat a) { if (a != 0) { glEnable(GL_POLYGON_OFFSET_FILL); glPolygonOffset(a, a); } else glDisable(GL_POLYGON_OFFSET_FILL); }
F(void, cul)(A, jboolean o) { if (o) glEnable(GL_CULL_FACE); else glDisable(GL_CULL_FACE); }
F(void, bln)(A, jint m) { if (m == 2) { glDisable(GL_BLEND); return; } glEnable(GL_BLEND);
  if (m == 3) glBlendFuncSeparate(GL_DST_COLOR, GL_ZERO, GL_ZERO, GL_ONE); else glBlendFunc(GL_ONE, m == 1 ? GL_ONE : GL_ONE_MINUS_SRC_ALPHA); }
F(void, onc)(A, jboolean m) { if (!m) { glDisable(GL_STENCIL_TEST); return; } glEnable(GL_STENCIL_TEST); glStencilFunc(GL_EQUAL, 0, 255); glStencilOp(GL_KEEP, GL_KEEP, GL_INCR); }
F(void, bnd)(A, jint y, jint h) { if (h > 0) { glEnable(GL_SCISSOR_TEST); glScissor(0, y, 16384, h); } else glDisable(GL_SCISSOR_TEST); }
