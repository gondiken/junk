// Shapes in space, drawn as chalk: a small rasteriser fills a buffer with surfaces (depth, normal, axis), and strokes are laid that follow
// them. Nothing is painted here: strokes and powder are written down (see Rec) and the game draws them in its own size.
#pragma once
#include <bits/stdc++.h>
using namespace std;
typedef float F;
struct V{F x,y,z;};
static V operator+(V a,V b){return{a.x+b.x,a.y+b.y,a.z+b.z};}
static V operator-(V a,V b){return{a.x-b.x,a.y-b.y,a.z-b.z};}
static V operator*(V a,F s){return{a.x*s,a.y*s,a.z*s};}
static F dot(V a,V b){return a.x*b.x+a.y*b.y+a.z*b.z;}
static V cross(V a,V b){return{a.y*b.z-a.z*b.y,a.z*b.x-a.x*b.z,a.x*b.y-a.y*b.x};}
static V norm(V a){F l=sqrtf(dot(a,a))+1e-9f;return a*(1/l);}
static F clampf(F x,F a=0,F b=1){return x<a?a:x>b?b:x;}
static F sst(F a,F b,F x){x=clampf((x-a)/(b-a));return x*x*(3-2*x);}
static F mixf(F a,F b,F t){return a+(b-a)*t;}
static V mixv(V a,V b,F t){return a+(b-a)*t;}
static mt19937 rng(7);
static F rnd(){return (rng()>>8)*(1.f/16777216.f);}
static F rr(F a,F b){return a+(b-a)*rnd();}
static F hsh(int x,int y){unsigned h=x*374761393u+y*668265263u;h=(h^(h>>13))*1274126177u;h^=h>>16;return (h&0xffffff)/16777215.f;}
static F vn(F x,F y){int i=floorf(x),j=floorf(y);F u=x-i,v=y-j;u=u*u*(3-2*u);v=v*v*(3-2*v);return mixf(mixf(hsh(i,j),hsh(i+1,j),u),mixf(hsh(i,j+1),hsh(i+1,j+1),u),v);}
static F fbm(F x,F y,int o=4){F s=0,a=.5,t=0;for(int i=0;i<o;i++){s+=a*vn(x,y);t+=a;a*=.5;x=x*2.03f+17;y=y*2.03f+31;}return s/t;}
static V hex(unsigned h){return{(h>>16&255)/255.f,(h>>8&255)/255.f,(h&255)/255.f};}
static const V WHITE=hex(0xf3efe2),CREAM=hex(0xf0d9b0),YEL=hex(0xf2c14e),ORA=hex(0xe8824a),COR=hex(0xf0654f),RUST=hex(0xa84a35),BLU=hex(0x7fb6e0),DBL=hex(0x3f6f9e),TEA=hex(0x5fb7a0),VIO=hex(0x8a78b8),PNK=hex(0xe9a0a8),HOT=hex(0xf080a8),DVI=hex(0x4d4670),UMB=hex(0x6d4036),SLATE=hex(0x23272a),GRE=hex(0x7cc87a);
struct P2{F x,y;};
static int w2=1200,h2=540;   // the buffer; one of its pixels is two of the picture's
// ---- what is written down
struct Grid{int x0,y0,cell,w,h;vector<F> p;};      // colours (not multiplied) and cover
struct Mark{int16_t q[6];uint8_t w,press,soft,alpha,r,g,b,joint;};
struct Rec{vector<Grid> grids;vector<Mark> marks;F ox=0,oy=0;} *rec=0;
static void quadr(P2 a,P2 m,P2 b,F w,V c,F press,F soft,F alpha,int joint){Mark k;F q[]={a.x,a.y,m.x,m.y,b.x,b.y};for(int i=0;i<6;i++)k.q[i]=(int16_t)clampf(roundf((q[i]-(i%2?rec->oy:rec->ox))*4),-32767,32767);
 auto u=[](F v){return (uint8_t)clampf(roundf(v*255),0,255);};k.w=clampf(roundf(w*8),1,255);k.press=u(press);k.soft=u(soft);k.alpha=u(alpha);k.r=u(c.x);k.g=u(c.y);k.b=u(c.z);k.joint=joint;rec->marks.push_back(k);}
/** One chalk stroke. press 0..1 fills the tooth of the slate; soft: powdered in; tap: thin ends. */
static void stroke(const vector<P2>&p,F w,V c,F press,F soft=0,F tap=1,F alpha=.93f){if(p.size()<2)return;F L=0;vector<F>s(p.size());for(size_t i=1;i<p.size();i++){L+=hypotf(p[i].x-p[i-1].x,p[i].y-p[i-1].y);s[i]=L;}if(L<1.5f)return;
 int n=max(1,(int)ceilf(L/70));auto at=[&](F d){size_t i=upper_bound(s.begin(),s.end(),d)-s.begin();if(i>=p.size())return p.back();if(i<1)i=1;F t=(d-s[i-1])/(s[i]-s[i-1]+1e-6f);return P2{mixf(p[i-1].x,p[i].x,t),mixf(p[i-1].y,p[i].y,t)};};
 for(int i=0;i<n;i++){P2 a=at(L*i/n),m=at(L*(i+.5f)/n),b=at(L*(i+1)/n);P2 k{2*m.x-.5f*(a.x+b.x),2*m.y-.5f*(a.y+b.y)};int j=(i>0?1:0)|(i<n-1?2:0);if(tap<=0)j|=3;quadr(a,k,b,w,c,press,soft,alpha,j);}}
static vector<P2> cr(const vector<P2>&p,int n=8){vector<P2>o;int m=p.size();if(m<3)return p;for(int i=0;i<m-1;i++){P2 a=p[max(0,i-1)],b=p[i],c=p[i+1],d=p[min(m-1,i+2)];for(int k=0;k<n;k++){F t=k/(F)n,t2=t*t,t3=t2*t;
 auto f=[&](F a,F b,F c,F d){return .5f*(2*b+(c-a)*t+(2*a-5*b+4*c-d)*t2+(3*b-a-3*c+d)*t3);};o.push_back({f(a.x,b.x,c.x,d.x),f(a.y,b.y,c.y,d.y)});}}o.push_back(p.back());return o;}
/** Powder: fn gives colour and cover for a pixel of the buffer (cover 0: nothing). Kept in coarse cells. */
static void powder(function<F(int,int,V&)> fn,int cell=8){int hc=cell/2;int x0=w2,y0=h2,x1=-1,y1=-1;int gw=(w2+hc-1)/hc,gh=(h2+hc-1)/hc;vector<F>q(gw*gh*4,0);
 for(int y=0;y<h2;y++)for(int x=0;x<w2;x++){V c{0,0,0};F a=fn(x,y,c);if(a<=.004f)continue;int i=(y/hc*gw+x/hc)*4;q[i]+=c.x*a;q[i+1]+=c.y*a;q[i+2]+=c.z*a;q[i+3]+=a;x0=min(x0,x/hc);x1=max(x1,x/hc);y0=min(y0,y/hc);y1=max(y1,y/hc);}
 if(x1<0)return;x0=max(0,x0-1);y0=max(0,y0-1);x1=min(gw-1,x1+1);y1=min(gh-1,y1+1);Grid g{(int)(x0*cell+cell/2-rec->ox),(int)(y0*cell+cell/2-rec->oy),cell,x1-x0+1,y1-y0+1,{}};
 for(int y=y0;y<=y1;y++)for(int x=x0;x<=x1;x++){int i=(y*gw+x)*4;F a=q[i+3];V c{0,0,0};if(a>0)c={q[i]/a,q[i+1]/a,q[i+2]/a};else{F s=0;for(int j=-1;j<=1;j++)for(int k=-1;k<=1;k++){int X=x+k,Y=y+j;if(X<0||Y<0||X>=gw||Y>=gh)continue;int o=(Y*gw+X)*4;c=c+V{q[o],q[o+1],q[o+2]};s+=q[o+3];}if(s>0)c=c*(1/s);}g.p.insert(g.p.end(),{c.x,c.y,c.z,a/(hc*hc)});}
 rec->grids.push_back(g);}
static void w16(FILE*f,int v){fputc(v>>8&255,f);fputc(v&255,f);}static void w32(FILE*f,int v){w16(f,v>>16);w16(f,v);}
static void writeRec(FILE*f,Rec&r){w16(f,r.grids.size());for(auto&g:r.grids){w16(f,g.x0);w16(f,g.y0);w16(f,g.cell);w16(f,g.w);w16(f,g.h);for(F v:g.p)fputc((int)clampf(roundf(v*255),0,255),f);}w32(f,r.marks.size());for(auto&m:r.marks){for(int i=0;i<6;i++)w16(f,(uint16_t)m.q[i]);fputc(m.w,f);fputc(m.press,f);fputc(m.soft,f);fputc(m.alpha,f);fputc(m.r,f);fputc(m.g,f);fputc(m.b,f);fputc(m.joint,f);}}
// ---- guide buffer
struct G{F z=1e9;V n{0,0,0},ax{1,0,0},w{0,0,0};int id=0,mat=0;};
static vector<G> gb;
struct Cam{V p{0,3.2f,-15};F pitch=0,yaw=0,f=1150;F cx=600,cy=270;}cam;
static V toCam(V a){V d=a-cam.p;F c=cosf(cam.yaw),s=sinf(cam.yaw);V e{d.x*c-d.z*s,d.y,d.x*s+d.z*c};c=cosf(cam.pitch);s=sinf(cam.pitch);return{e.x,e.y*c-e.z*s,e.y*s+e.z*c};}
static V rotCam(V d){F c=cosf(cam.yaw),s=sinf(cam.yaw);V e{d.x*c-d.z*s,d.y,d.x*s+d.z*c};c=cosf(cam.pitch);s=sinf(cam.pitch);return{e.x,e.y*c-e.z*s,e.y*s+e.z*c};}
static V rotInv(V d){F c=cosf(cam.pitch),s=sinf(cam.pitch);V e{d.x,d.y*c+d.z*s,-d.y*s+d.z*c};c=cosf(cam.yaw);s=sinf(cam.yaw);return{e.x*c+e.z*s,e.y,-e.x*s+e.z*c};}
static P2 proj(V a){V c=toCam(a);return{(cam.cx+cam.f*c.x/c.z)*2,(cam.cy-cam.f*c.y/c.z)*2};}
struct Q{V p;F r;};
static function<V(V)> xf; static function<bool(V)> clipF; static int nid=100;
static void ball(V wp,F r,V ax,int id,int mat){V c=toCam(wp);if(c.z<1)return;F R=max(.6f,cam.f*r/c.z),sx=cam.cx+cam.f*c.x/c.z,sy=cam.cy-cam.f*c.y/c.z;V a=rotCam(ax);
 for(int y=max(0.f,sy-R);y<=min<F>(h2-1,sy+R+1);y++)for(int x=max(0.f,sx-R);x<=min<F>(w2-1,sx+R+1);x++){F u=(x-sx)/R,v=(y-sy)/R,d=u*u+v*v;if(d>1)continue;F k=sqrtf(1-d),z=c.z-r*k;G&g=gb[y*w2+x];if(z<g.z){g.z=z;g.n={u,-v,-k};g.ax=a;g.id=id;g.mat=mat;g.w=wp;}}}
static void tube(vector<Q> q,int mat,int id=-1,bool curve=true){if(id<0)id=nid++;int m=q.size();if(xf)for(auto&k:q)k.p=xf(k.p);
 for(int i=0;i<m-1;i++){Q a=q[max(0,i-1)],b=q[i],c=q[i+1],d=q[min(m-1,i+2)];V dl=c.p-b.p;F len=sqrtf(dot(dl,dl));int n=max(2,(int)(len/(.12f*min(b.r,c.r)+.008f)));
  auto at=[&](F t){F t2=t*t,t3=t2*t;if(!curve||m<3)return mixv(b.p,c.p,t);return (b.p*2+(c.p-a.p)*t+(a.p*2-b.p*5+c.p*4-d.p)*t2+(b.p*3-a.p-c.p*3+d.p)*t3)*.5f;};
  V pr=at(0);for(int k=0;k<=n;k++){F t=k/(F)n;V p=at(t);V ax=k?p-pr:at(.02f)-p;pr=p;if(clipF&&clipF(p))continue;ball(p,mixf(b.r,c.r,t),norm(ax),id,mat);}}}
/** A flat face, corners in order. */
static void face(vector<V> q,int mat,int id=-1,V ax={1,0,0}){if(id<0)id=nid++;if(xf)for(auto&p:q)p=xf(p);V n=norm(cross(q[1]-q[0],q[2]-q[0]));vector<V>c;for(auto&p:q)c.push_back(toCam(p));V nc=rotCam(n);if(nc.z>0)nc=nc*-1;V a=rotCam(xf?xf(ax)-xf({0,0,0}):ax);a=norm(a);
 for(size_t t=1;t+1<c.size();t++){V p[3]={c[0],c[t],c[t+1]};F X[3],Y[3];for(int i=0;i<3;i++){X[i]=cam.cx+cam.f*p[i].x/p[i].z;Y[i]=cam.cy-cam.f*p[i].y/p[i].z;}F ar=(X[1]-X[0])*(Y[2]-Y[0])-(X[2]-X[0])*(Y[1]-Y[0]);if(fabsf(ar)<1e-4f)continue;
  int x0=max(0.f,floorf(min({X[0],X[1],X[2]}))),x1=min<F>(w2-1,ceilf(max({X[0],X[1],X[2]}))),y0=max(0.f,floorf(min({Y[0],Y[1],Y[2]}))),y1=min<F>(h2-1,ceilf(max({Y[0],Y[1],Y[2]})));
  for(int y=y0;y<=y1;y++)for(int x=x0;x<=x1;x++){F l1=((x-X[0])*(Y[2]-Y[0])-(X[2]-X[0])*(y-Y[0]))/ar,l2=((X[1]-X[0])*(y-Y[0])-(x-X[0])*(Y[1]-Y[0]))/ar,l0=1-l1-l2;if(l0<-.001f||l1<-.001f||l2<-.001f)continue;F z=1/(l0/p[0].z+l1/p[1].z+l2/p[2].z);G&g=gb[y*w2+x];if(z<g.z){g.z=z;g.n=nc;g.ax=a;g.id=id;g.mat=mat;g.w=xf?q[0]:q[0];}}}}
static V L0=norm({-.55f,.62f,-.56f});
static F tone(const G&g,V L){return clampf(dot(g.n,L)*.62f+.38f);}
static vector<P2> trace(F x,F y,function<P2(const G&,F,F)> dir,F len,int id,bool both=true,F zt=.35f){vector<P2>a{{x,y}},b;for(int s=0;s<(both?2:1);s++){F X=x,Y=y;P2 pd{0,0};vector<P2>&o=s?b:a;int ix=X/2,iy=Y/2;F z0=gb[iy*w2+ix].z;
  for(F l=0;l<len/(both?2:1);l+=5){int i=X/2,j=Y/2;if(i<0||j<0||i>=w2||j>=h2)break;const G&g=gb[j*w2+i];if((id>=0&&g.id!=id)||fabsf(g.z-z0)>zt)break;z0=g.z;P2 d=dir(g,X,Y);F m=hypotf(d.x,d.y);if(m<1e-4f)break;d={d.x/m,d.y/m};if(l==0){if(s)d={-d.x,-d.y};}else if(d.x*pd.x+d.y*pd.y<0)d={-d.x,-d.y};pd=d;X+=d.x*5;Y+=d.y*5;o.push_back({X,Y});}}
 reverse(b.begin(),b.end());b.insert(b.end(),a.begin(),a.end());return b;}
/** Edge pixels become long lines: neighbours are followed, and the line is smoothed. */
static void lines(vector<unsigned char>&E,F w,V c,F press,F alpha,int least=5){static const int dx[]={1,0,-1,0,1,1,-1,-1},dy[]={0,1,0,-1,1,-1,1,-1};
 for(int s=0;s<2;s++)for(int y=0;y<h2;y++)for(int x=0;x<w2;x++){if(!E[y*w2+x])continue;if(s==0){int n=0;for(int k=0;k<8;k++){int X=x+dx[k],Y=y+dy[k];n+=X>=0&&Y>=0&&X<w2&&Y<h2&&E[Y*w2+X];}if(n!=1)continue;}
  vector<P2>p;int X=x,Y=y;while(true){p.push_back({X*2.f+1,Y*2.f+1});E[Y*w2+X]=0;int b=-1;for(int k=0;k<8;k++){int A=X+dx[k],B=Y+dy[k];if(A<0||B<0||A>=w2||B>=h2||!E[B*w2+A])continue;b=k;break;}if(b<0)break;X+=dx[b];Y+=dy[b];}
  if((int)p.size()<least)continue;for(int r=0;r<3;r++){auto q=p;for(size_t i=1;i+1<p.size();i++)p[i]={(q[i-1].x+2*q[i].x+q[i+1].x)/4,(q[i-1].y+2*q[i].y+q[i+1].y)/4};}
  // breathe: the hand presses harder here than there
  size_t i=0;while(i+2<p.size()){size_t n=min(p.size()-i,(size_t)(rr(30,90)));vector<P2>q(p.begin()+i,p.begin()+i+n);stroke(q,w*rr(.75,1.25),c,press*rr(.85,1.12),.05f,.35f,alpha*rr(.8,1));i+=n-1;}}}
static void outline(int a,int b,F w,F press,F jump=.22f,V c=WHITE,F alpha=.95f){vector<unsigned char>E(w2*h2,0);for(int y=1;y<h2-1;y++)for(int x=1;x<w2-1;x++){const G&g=gb[y*w2+x];bool in=g.mat>=a&&g.mat<=b;const G*n[2]={&gb[y*w2+x+1],&gb[(y+1)*w2+x]};for(auto q:n){bool i2=q->mat>=a&&q->mat<=b;if(in!=i2||(in&&(fabsf(q->z-g.z)>jump||(g.id!=q->id&&dot(g.n,q->n)<.55f))))E[y*w2+x]=1;}}lines(E,w,c,press,alpha);}
/** Bare slate round a figure, so that it stands clear of what is behind it. */
static void rim(int a,int b,int grow,F k){vector<F>dd(w2*h2,99);for(int y=0;y<h2;y++)for(int x=0;x<w2;x++){auto in=[&](int X,int Y){return X>=0&&Y>=0&&X<w2&&Y<h2&&gb[Y*w2+X].mat>=a&&gb[Y*w2+X].mat<=b;};if(!in(x,y))continue;dd[y*w2+x]=0;if(!in(x-1,y)||!in(x+1,y)||!in(x,y-1)||!in(x,y+1))for(int j=-grow;j<=grow;j++)for(int i=-grow;i<=grow;i++){int X=x+i,Y=y+j;if(X>=0&&Y>=0&&X<w2&&Y<h2)dd[Y*w2+X]=min(dd[Y*w2+X],hypotf(i,j));}}
 powder([&](int x,int y,V&c){c=SLATE;F d=dd[y*w2+x];return d>=99?0:k*(d==0?1:1-sst(0,grow,d));});}
typedef function<V(F)> Ramp;
static V boneRamp(F t){if(t<.35f)return mixv(DVI,BLU,t/.35f*.8f);if(t<.62f)return mixv(BLU,CREAM,(t-.35f)/.27f);return mixv(CREAM,WHITE,clampf((t-.62f)/.25f));}
static V furRamp(F t){if(t<.25f)return mixv(DVI,UMB,t*4);if(t<.5f)return mixv(UMB,RUST,(t-.25f)*4);if(t<.72f)return mixv(RUST,ORA,(t-.5f)/.22f);if(t<.9f)return mixv(ORA,YEL,(t-.72f)/.18f);return mixv(YEL,CREAM,clampf((t-.9f)*8));}
static F farZ=1e9,farK=.72f;  // things behind this plane are dimmer
static F ltone(const G&g){F t=clampf(dot(g.n,L0)*.85f+.12f);return t*(1-farK*sst(farZ-.7f,farZ+.8f,g.z));}
static vector<int> pixels(int a,int b){vector<int>px;for(int i=0;i<w2*h2;i++)if(gb[i].mat>=a&&gb[i].mat<=b)px.push_back(i);shuffle(px.begin(),px.end(),rng);return px;}
/** Hatching across the form, and long lights along it. */
static void hatch(int a,int b,Ramp ramp,F dens=1,F pow_=.68f,F wid=1,F len=1,F lights=1,bool along=false){
 powder([&](int x,int y,V&c){const G&g=gb[y*w2+x];if(g.mat<a||g.mat>b)return 0.f;F t=ltone(g);c=ramp(t);return pow_*(.10f+.9f*t*t);});
 auto px=pixels(a,b);int N=px.size()/9*dens;for(int k=0;k<N&&k<(int)px.size();k++){int i=px[k];const G&g=gb[i];F t=ltone(g);F pass=k/(F)N;if(t<pass*.85f)continue;V c=ramp(clampf(t+rr(-.08,.08)));
  auto p=trace((i%w2)*2,(i/w2)*2,[&](const G&g,F,F){if(along)return P2{g.ax.x,-g.ax.y};V d=cross(g.ax,g.n);return P2{d.x,-d.y};},rr(14,44)*len,g.id);stroke(p,rr(2.5,5)*wid,c,.34f+.42f*t);}
 for(int k=0;k<N/3*lights;k++){int i=px[rng()%px.size()];const G&g=gb[i];F t=ltone(g);if(t<.80f)continue;auto p=trace((i%w2)*2,(i/w2)*2,[](const G&g,F,F){return P2{g.ax.x,-g.ax.y};},rr(20,60)*len,g.id);stroke(p,rr(3,6)*wid,ramp(1),.85f);}}
static void fur(int a,int b,Ramp ramp,F len=1,F dens=1,F dirx=-.35f,F y0=0,F y1=5){
 auto ft=[&](const G&g){F t=clampf(dot(g.n,L0)*.80f+.22f);return t*mixf(.60f,.92f,sst(y0,y1,g.w.y))*(1-farK*sst(farZ-.7f,farZ+.8f,g.z));};
 powder([&](int x,int y,V&c){const G&g=gb[y*w2+x];if(g.mat<a||g.mat>b)return 0.f;c=ramp(ft(g)*.85f);return .80f;});
 auto px=pixels(a,b);int N=px.size()/7*dens;for(int k=0;k<N;k++){int i=px[k];const G&g=gb[i];F t=ft(g);F pass=k/(F)N;F cl=vn((i%w2)*.05f,(i/w2)*.018f);F tt=clampf(t*1.02f+.45f*(cl-.5f)+rr(-.07,.07));if(tt<pass*.8f-.08f)continue;
  F X=(i%w2)*2,Y=(i/w2)*2;F bend=(vn(X*.008f,Y*.008f)-.5f)*2.2f;V dn{dirx,-1,-.3f};V d=dn-g.n*dot(dn,g.n);F an=atan2f(-d.y,d.x)+bend*.35f,L=rr(34,95)*len,cu=rr(-.5,.5)+bend*.5f;vector<P2>p;F x=X,y=Y;for(int s=0;s<=8;s++){p.push_back({x,y});x+=cosf(an)*L/8;y+=sinf(an)*L/8;an+=cu/8;}stroke(p,rr(2.6,6.2)*(.6f+.4f*len),ramp(tt),.5f+.32f*tt);}}
static void fresh(int w,int h){w2=w;h2=h;gb.assign(w*h,G());xf=nullptr;clipF=nullptr;farZ=1e9;farK=.72f;}
