// Offscreen OpenGL ES 2 for desktop checks: a surfaceless EGL context, one framebuffer, and JNI entry points.
#include <EGL/egl.h>
#include <EGL/eglext.h>
#include <GLES2/gl2.h>
#include <jni.h>
#include <stdio.h>
#include <stdlib.h>
#define F(r, n) JNIEXPORT r JNICALL Java_penny_desktop_DesktopGl_##n
static int W, H;
static GLuint screen;
static void check(const char *w) {
  GLenum e = glGetError();
  if (e) { fprintf(stderr, "GL error %x in %s\n", e, w); exit(3); }
}
static GLuint frame(int w, int h, GLuint *tex) {
  GLuint f, t, d;
  glGenFramebuffers(1, &f); glBindFramebuffer(GL_FRAMEBUFFER, f);
  glGenTextures(1, &t); glBindTexture(GL_TEXTURE_2D, t);
  glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, 0);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
  glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, t, 0);
  glGenRenderbuffers(1, &d); glBindRenderbuffer(GL_RENDERBUFFER, d);
  glRenderbufferStorage(GL_RENDERBUFFER, w == h ? GL_DEPTH_COMPONENT16 : 0x81A6, w, h);
  glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, d);
  if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE) { fprintf(stderr, "incomplete frame\n"); exit(5); }
  *tex = t;
  return f;
}
F(void, init)(JNIEnv *j, jclass c, jint w, jint h) {
  PFNEGLGETPLATFORMDISPLAYEXTPROC gp = (void *)eglGetProcAddress("eglGetPlatformDisplayEXT");
  EGLDisplay d = gp(EGL_PLATFORM_SURFACELESS_MESA, EGL_DEFAULT_DISPLAY, NULL);
  if (!eglInitialize(d, NULL, NULL)) { fprintf(stderr, "no EGL\n"); exit(2); }
  eglBindAPI(EGL_OPENGL_ES_API);
  EGLint ca[] = {EGL_RENDERABLE_TYPE, EGL_OPENGL_ES2_BIT, EGL_SURFACE_TYPE, 0, EGL_NONE};
  EGLConfig cf;
  EGLint n;
  eglChooseConfig(d, ca, &cf, 1, &n);
  EGLint xa[] = {EGL_CONTEXT_CLIENT_VERSION, 2, EGL_NONE};
  eglMakeCurrent(d, EGL_NO_SURFACE, EGL_NO_SURFACE, eglCreateContext(d, cf, EGL_NO_CONTEXT, xa));
  W = w; H = h;
  GLuint t;
  screen = frame(w, h, &t);
  check("init");
}
F(void, read)(JNIEnv *j, jclass c, jbyteArray o) {
  check("frame");
  glBindFramebuffer(GL_FRAMEBUFFER, screen);
  jbyte *p = (*j)->GetByteArrayElements(j, o, 0);
  glPixelStorei(GL_PACK_ALIGNMENT, 1);
  glReadPixels(0, 0, W, H, GL_RGBA, GL_UNSIGNED_BYTE, p);
  (*j)->ReleaseByteArrayElements(j, o, p, 0);
}
static GLuint sh(GLenum t, const char *s) {
  GLuint x = glCreateShader(t);
  GLint ok;
  glShaderSource(x, 1, &s, 0); glCompileShader(x); glGetShaderiv(x, GL_COMPILE_STATUS, &ok);
  if (!ok) { char b[4000]; glGetShaderInfoLog(x, 4000, 0, b); fprintf(stderr, "shader: %s\n%s\n", b, s); exit(4); }
  return x;
}
F(jint, prog)(JNIEnv *j, jclass c, jstring v, jstring f, jobjectArray a) {
  GLuint p = glCreateProgram();
  glAttachShader(p, sh(GL_VERTEX_SHADER, (*j)->GetStringUTFChars(j, v, 0)));
  glAttachShader(p, sh(GL_FRAGMENT_SHADER, (*j)->GetStringUTFChars(j, f, 0)));
  for (int i = 0; i < (*j)->GetArrayLength(j, a); i++)
    glBindAttribLocation(p, i, (*j)->GetStringUTFChars(j, (*j)->GetObjectArrayElement(j, a, i), 0));
  GLint ok;
  glLinkProgram(p); glGetProgramiv(p, GL_LINK_STATUS, &ok);
  if (!ok) { char b[4000]; glGetProgramInfoLog(p, 4000, 0, b); fprintf(stderr, "link: %s\n", b); exit(4); }
  return p;
}
F(jint, uni)(JNIEnv *j, jclass c, jint p, jstring s) { return glGetUniformLocation(p, (*j)->GetStringUTFChars(j, s, 0)); }
F(void, useP)(JNIEnv *j, jclass c, jint p) { glUseProgram(p); }
F(void, u1)(JNIEnv *j, jclass c, jint l, jfloat a) { glUniform1f(l, a); }
F(void, u3)(JNIEnv *j, jclass c, jint l, jfloat x, jfloat y, jfloat z) { glUniform3f(l, x, y, z); }
F(void, u4)(JNIEnv *j, jclass c, jint l, jfloat x, jfloat y, jfloat z, jfloat w) { glUniform4f(l, x, y, z, w); }
F(void, um)(JNIEnv *j, jclass c, jint l, jfloatArray a) {
  jfloat p[16]; (*j)->GetFloatArrayRegion(j, a, 0, 16, p); glUniformMatrix4fv(l, 1, GL_FALSE, p);
}
F(void, u1i)(JNIEnv *j, jclass c, jint l, jint u) { glUniform1i(l, u); }
F(jint, buf)(JNIEnv *j, jclass c, jfloatArray a) {
  GLuint x;
  glGenBuffers(1, &x); glBindBuffer(GL_ARRAY_BUFFER, x);
  jfloat *p = (*j)->GetFloatArrayElements(j, a, 0);
  glBufferData(GL_ARRAY_BUFFER, (*j)->GetArrayLength(j, a) * 4L, p, GL_STATIC_DRAW);
  (*j)->ReleaseFloatArrayElements(j, a, p, JNI_ABORT);
  return x;
}
F(void, delB)(JNIEnv *j, jclass c, jint b) { GLuint x = b; glDeleteBuffers(1, &x); }
F(void, tris)(JNIEnv *j, jclass c, jint b, jint n) {
  static const int s[] = {3, 3, 3, 2};
  long o = 0;
  glBindBuffer(GL_ARRAY_BUFFER, b);
  for (int i = 0; i < 4; i++) { glEnableVertexAttribArray(i); glVertexAttribPointer(i, s[i], GL_FLOAT, 0, 44, (void *)o); o += s[i] * 4; }
  glDrawArrays(GL_TRIANGLES, 0, n); check("draw");
}
F(jint, tex)(JNIEnv *j, jclass c, jint w, jint h, jint k, jbyteArray a, jboolean r) {
  GLuint t;
  glGenTextures(1, &t); glActiveTexture(GL_TEXTURE0); glBindTexture(GL_TEXTURE_2D, t); glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
  GLenum f = k == 3 ? GL_RGB : GL_RGBA;
  jbyte *p = (*j)->GetByteArrayElements(j, a, 0);
  glTexImage2D(GL_TEXTURE_2D, 0, f, w, h, 0, f, GL_UNSIGNED_BYTE, p);
  (*j)->ReleaseByteArrayElements(j, a, p, JNI_ABORT);
  int two = !(w & (w - 1)) && !(h & (h - 1));
  if (two) glGenerateMipmap(GL_TEXTURE_2D);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, two ? GL_LINEAR_MIPMAP_LINEAR : GL_LINEAR);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, r ? GL_REPEAT : GL_CLAMP_TO_EDGE);
  glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, r ? GL_REPEAT : GL_CLAMP_TO_EDGE);
  check("texture");
  return t;
}
F(void, delT)(JNIEnv *j, jclass c, jint t) { GLuint x = t; glDeleteTextures(1, &x); }
F(void, bindT)(JNIEnv *j, jclass c, jint u, jint t) { glActiveTexture(GL_TEXTURE0 + u); glBindTexture(GL_TEXTURE_2D, t); }
F(void, targ)(JNIEnv *j, jclass c, jint s, jintArray o) {
  GLuint t; jint r[2];
  r[0] = frame(s, s, &t); r[1] = t;
  (*j)->SetIntArrayRegion(j, o, 0, 2, r); check("target");
}
F(void, to)(JNIEnv *j, jclass c, jint f, jint w, jint h) { glBindFramebuffer(GL_FRAMEBUFFER, f ? f : screen); glViewport(0, 0, w, h); }
F(void, clr)(JNIEnv *j, jclass c, jfloat r, jfloat g, jfloat b) { glDepthMask(1); glClearColor(r, g, b, 1); glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT); }
F(void, clrD)(JNIEnv *j, jclass c) { glDepthMask(1); glClear(GL_DEPTH_BUFFER_BIT); }
F(void, md)(JNIEnv *j, jclass c, jint b, jboolean t, jboolean w) {
  if (b) { glEnable(GL_BLEND); if (b == 1) glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC_ALPHA); else glBlendFunc(GL_ZERO, GL_ONE_MINUS_SRC_ALPHA); } else glDisable(GL_BLEND);
  if (t) { glEnable(GL_DEPTH_TEST); glDepthFunc(GL_LEQUAL); } else glDisable(GL_DEPTH_TEST);
  glDepthMask(w);
}
