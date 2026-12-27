// Writes the backdrops: assets/land0..5.bin, each three screens of 2400 x 1080 (120 pixels are one unit of the game).
#include "chalk.h"
static const int SC=3;
static F seed_=0,amp=1;static int kind=0;
static F Hgt(F x,F z){
 if(kind==0)return -4.5f+(fbm(x*.055f+seed_,z*.06f+1,4)-.36f)*(10+z*.42f)*amp;
 if(kind==3)return -4.2f+(fbm(x*.06f+seed_,z*.07f+1,4)-.40f)*(7+z*.22f);
 if(kind==4){F v=-3.4f;static const F c[][5]={{-24,17,3.6f,.9f,0},{3,24,5.6f,.62f,1},{28,16,3.4f,.8f,2},{52,25,5.2f,.7f,0},{74,17,3.8f,.8f,1},{-6,40,7,.35f,2},{40,42,8,.33f,0}};for(auto&k:c){F r=hypotf(x-k[0],z-k[1]);if(k[4]==0)v+=k[2]*sinf(r*k[3]*2.2f+1.57f)/(1+r*.42f);else if(k[4]==1)v+=k[2]*expf(-r*r*k[3]*.05f)*(1+.25f*cosf(r*1.7f));else v+=k[2]*expf(-r*r*k[3]*.04f)*(x-k[0])*.45f;}return v;}
 return -9;}
static void terrain(F x0){F lim=kind==4?70:120;
 #pragma omp parallel for schedule(dynamic,8)
 for(int y=0;y<h2;y++)for(int x=0;x<w2;x++){V d=norm({(x-cam.cx)/cam.f,-(y-cam.cy)/cam.f,1});F t=17,pt=t;bool hit=false;while(t<lim){V p=cam.p+d*t;if(p.y>14&&d.y>0)break;F h=Hgt(p.x,p.z);if(p.y<h||p.y<-6.2f){hit=true;break;}pt=t;t+=max(.05f,min((p.y-h)*.22f,.05f+t*.012f));}
  if(!hit)continue;for(int k=0;k<8;k++){F m=(t+pt)/2;V p=cam.p+d*m;if(p.y<Hgt(p.x,p.z)||p.y<-6.2f)t=m;else pt=m;}
  V p=cam.p+d*t;F e=.04f+.004f*t;F hx=Hgt(p.x+e,p.z)-Hgt(p.x-e,p.z),hz=Hgt(p.x,p.z+e)-Hgt(p.x,p.z-e);V n=norm({-hx,2*e,-hz});G&g=gb[y*w2+x];int m=3;if(p.y<=-6.15f){m=4;n={0,1,0};}g.z=p.z;g.n=n;g.w=p;g.mat=g.id=m;g.ax=norm(cross(n,{0,1,0}));}}
struct Pal{V a,b,line,far;}pal;
static F mist(const G&g){F lo=mixf(-6,-1,sst(4,30,g.w.z)),hi=mixf(-1.5f,5.5f,sst(4,30,g.w.z));if(kind==3){lo-=2;hi-=2;}return .20f+.85f*sst(lo,hi,g.w.y);}
static void hills(F lv,F dens){
 powder([&](int x,int y,V&c){const G&g=gb[y*w2+x];if(g.mat!=3)return 0.f;F t=tone(g,L0),fz=sst(4,50,g.w.z);c=mixv(mixv(pal.a,pal.b,sst(.35f,.65f,fbm(g.w.x*.07f,g.w.z*.07f,2))),pal.far,fz);return (.03f+.34f*t*t)*(1-.35f*fz)*mist(g);},12);
 powder([&](int x,int y,V&c){const G&g=gb[y*w2+x];if(g.mat!=4)return 0.f;c=DBL;return .50f*(1-.6f*sst(300,540,y));},12);
 for(int k=0;k<26000*dens;k++){int x=rnd()*w2,y=rnd()*h2;const G&g=gb[y*w2+x];if(g.mat==3){F t=tone(g,L0),fz=sst(4,55,g.w.z),mi=mist(g);if(rnd()>(.08f+.8f*t)*(.25f+.75f*mi))continue;V c=mixv(rnd()<.5?pal.a:pal.b,pal.far,fz*.8f);c=mixv(c,WHITE,clampf(t*1.5f-.75f)*.8f);
   auto p=trace(x*2,y*2,[](const G&g,F,F){V d=cross(g.ax,g.n);return P2{d.x,-d.y};},rr(30,85)*(1-.5f*fz),3,true,2.5f);stroke(p,rr(2.5f,6)*(1-.4f*fz),c,(.26f+.30f*t)*(.55f+.45f*mi),0,1,.55f+.35f*mi);}
  if(g.mat==4&&rnd()<.6f){F f=1-.7f*sst(330,540,y);if(rnd()>f)continue;P2 a{x*2.f,y*2.f};F L=rr(20,60);stroke({a,{a.x+L*.3f,a.y-3},{a.x+L*.7f,a.y+3},{a.x+L,a.y}},rr(2,5),rnd()<.35?WHITE:BLU,.5f*f+.1f);}}
 vector<unsigned char>S(w2*h2,0),A(w2*h2,0),B(w2*h2,0);auto lev=[&](const G&g){return (int)floorf(g.w.y/(lv*(1+sst(8,40,g.w.z)))+100);};
 for(int y=1;y<h2-1;y++)for(int x=1;x<w2-1;x++){const G&g=gb[y*w2+x],&a=gb[y*w2+x+1],&b=gb[(y+1)*w2+x];if(g.mat!=3&&a.mat!=3&&b.mat!=3)continue;auto far=[&](const G&q){return fabsf(min(q.z,200.f)-min(g.z,200.f))>1.2f+min(g.z,60.f)*.06f;};if(far(a)||far(b)){S[y*w2+x]=1;continue;}
  if(kind==4){F s=g.w.z>32?3:1.5f;auto cell=[&](F v){return (int)floorf(v/s+1000);};if(cell(g.w.x)!=cell(a.w.x)||cell(g.w.x)!=cell(b.w.x))A[y*w2+x]=1;if(cell(g.w.z)!=cell(a.w.z)||cell(g.w.z)!=cell(b.w.z))B[y*w2+x]=1;continue;}
  int l=lev(g);if(l!=lev(a)||l!=lev(b)){int q=max({l,lev(a),lev(b)});F mi=mist(g);if(mi<.35f&&rnd()<.5f)continue;(q%4==0?A:B)[y*w2+x]=1;}}
 lines(S,3.4f,WHITE,.62f,.85f,6);if(kind==4){lines(A,3.2f,pal.line,.62f,.8f,6);lines(B,3.2f,pal.line,.62f,.8f,6);}else{lines(A,2.8f,pal.line,.5f,.62f,8);lines(B,2.2f,pal.line,.42f,.40f,10);}}
static void circle(F x,F y,F r,F w,V c,F press,F al=.9f){vector<P2>o;for(int k=0;k<=70;k++){F t=k*6.2832f/70;o.push_back({x+r*cosf(t),y+r*sinf(t)});}stroke(o,w,c,press,0,0,al);}
static void glow(F x,F y,F r,V col,F a){powder([&](int X,int Y,V&c){F d=hypotf(X*2-x,Y*2-y)/r;if(d>=1)return 0.f;c=col;F f=1-d*d;return a*f*f;},12);}
static void fillq(const vector<P2>&q,V c,F step=5,F press=.75f,F al=.9f){F y0=1e9,y1=-1e9;for(auto&p:q){y0=min(y0,p.y);y1=max(y1,p.y);}for(F y=y0+2;y<y1;y+=step){vector<F>xs;for(size_t i=0;i<q.size();i++){P2 a=q[i],b=q[(i+1)%q.size()];if((a.y>y)!=(b.y>y))xs.push_back(a.x+(b.x-a.x)*(y-a.y)/(b.y-a.y));}sort(xs.begin(),xs.end());for(size_t i=0;i+1<xs.size();i+=2)if(xs[i+1]-xs[i]>2)stroke({{xs[i],y+rr(-1,1)},{xs[i+1],y+rr(-1,1)}},step*1.5f,c,press,.35f,.3f,al);}}
static void star(F x,F y,F r,V c){for(int k=0;k<4;k++){F a=k*3.1416f/4+.2f,q=k%2?r*.5f:r;stroke({{x-cosf(a)*q,y-sinf(a)*q},{x+cosf(a)*q,y+sinf(a)*q}},max(2.f,r*.18f),c,.8f);}}
static void compass(F x,F y,F r){glow(x,y,r*2.3f,YEL,.30f);for(int k=0;k<16;k++){F a=k*6.2832f/16-1.5708f,q=k%4==0?r*1.5f:k%2==0?r*1.05f:r*.78f,w=k%4==0?.20f:.13f;P2 t{x+q*cosf(a),y+q*sinf(a)},l{x+r*.42f*cosf(a-w*2),y+r*.42f*sinf(a-w*2)},m{x+r*.42f*cosf(a+w*2),y+r*.42f*sinf(a+w*2)};if(k%2==0){fillq({t,l,{x,y}},YEL,4,.8f);fillq({t,m,{x,y}},ORA,4,.55f);stroke({l,t,m},3.5f,WHITE,.7f,0,0);}else stroke({{x+r*.55f*cosf(a),y+r*.55f*sinf(a)},t},3,YEL,.6f);}for(F R:{r*.62f,r*.68f,r*1.18f})circle(x,y,R,2.6f,WHITE,.5f,.7f);for(int k=0;k<72;k++){F a=k*6.2832f/72,R=k%6?r*1.18f:r*1.14f;stroke({{x+R*cosf(a),y+R*sinf(a)},{x+r*1.24f*cosf(a),y+r*1.24f*sinf(a)}},2,WHITE,.5f);}}
static void cloud(F cx,F cy,F s,int sd){mt19937 q(sd);auto R=[&](F a,F b){return a+(b-a)*(q()%10000)/10000.f;};int id=nid++;for(int k=0;k<11;k++){F u=k/10.f*2-1;ball({cx+u*2.6f*s+R(-.2,.2)*s,cy+(1-u*u)*R(.2,1.0)*s,20+R(-.6,.6)},s*(.55f+.6f*(1-u*u))*R(.8,1.15),{1,0,0},id,5);}}
static F stave(int k,F x){static const F b[]={470,610,755},a[]={92,70,46};return b[k]+a[k]*sinf(x*.0031f*(1+.25f*k)+k*1.9f+.4f)+a[k]*.45f*sinf(x*.0071f+k*2.7f);}
static void music(F X0){V c1[]={VIO,DBL,TEA},c2[]={PNK,BLU,YEL};for(int k=0;k<3;k++){F gap=26+6*k;auto nxt=[&](F x){return k<2?stave(k+1,x):2000.f;};
  powder([&](int x,int y,V&c){F X=X0+x*2,d=(y*2-stave(k,X))/(gap*4+250);if(d<0||d>1||y*2>nxt(X))return 0.f;c=mixv(c2[k],c1[k],sst(0,.35f,d));return .50f*powf(1-d,1.5f);},12);
  for(int i=0;i<4200;i++){F x=rr(-20,2420),d=rnd()*rnd(),X=X0+x,y=stave(k,X)+d*(gap*4+180);if(y>nxt(X)-20)continue;F sl=(stave(k,X+8)-stave(k,X-8))/16,L=rr(30,90)*(1-d*.5f),a=1.25f+sl*.8f+.4f*(vn(X*.01f,k)-.5f);vector<P2>p;for(int q=0;q<=6;q++){P2 z{x+cosf(a)*L*q/6,y+sinf(a)*L*q/6};if(z.y>nxt(X0+z.x)-4)break;p.push_back(z);}F lit=clampf(.55f-sl*1.1f+rr(-.15,.15));stroke(p,rr(2.5,6),mixv(c1[k],mixv(c2[k],WHITE,.35f),clampf(lit*(1.2f-d))),(.55f-.32f*d)*(.55f+.6f*lit),0,1,.85f-.5f*d);}
  for(int l=0;l<5;l++){vector<P2>p;auto fl=[&](){if(p.size()>2)stroke(p,l==0?5.5f:3.8f,WHITE,l==0?.80f:.66f,.1f,0,.9f);p.clear();};for(int x=-20;x<=2420;x+=14){F y=stave(k,X0+x)+l*gap+1.5f*sinf((X0+x)*.013f+l);if(y<nxt(X0+x)-3)p.push_back({(F)x,y});else fl();}fl();}
  for(int i=0;i<4;i++){F x=200+i*600+k*170+rr(-80,80),y=stave(k,X0+x)+gap*(i%3);if(y>nxt(X0+x)-20)continue;F s=15+3*k;V c=(i+k)%3==0?COR:(i+k)%3==1?PNK:YEL;vector<P2>o;for(int q=0;q<24;q++){F t=q*6.2832f/24,u=1.25f*s*cosf(t),v=.85f*s*sinf(t);o.push_back({x+u*.955f+v*.29f,y-u*.29f+v*.955f});}fillq(o,c,4,.85f);stroke({{x+1.1f*s,y-.2f*s},{x+1.1f*s,y-6*s}},s*.32f,c,.9f,.2f);if(i%2)stroke(cr({{x+1.1f*s,y-6*s},{x+2.1f*s,y-4.6f*s},{x+3.1f*s,y-3.8f*s},{x+2.8f*s,y-2.4f*s}}),s*.45f,c,.9f,.2f);}}}
static F wave(int k,F x){F q=x*(.0052f-.0008f*k)+k*1.7f;F b=560+k*105;F s=sinf(q)+.35f*sinf(2*q+.6f);return b-s*(20+k*9)-14*sinf(x*.0013f+k);}
static void sea(F X0){for(int k=0;k<5;k++){auto nxt=[&](F x){return k<4?wave(k+1,x):2000.f;};V c=mixv(DBL,TEA,k*.16f);
  powder([&](int x,int y,V&o){F X=X0+x*2,d=y*2-wave(k,X);if(d<0||y*2>nxt(X))return 0.f;o=c;return .46f*(1-.7f*clampf(d/210));},12);
  for(int i=0;i<2600;i++){F x=rr(-20,2420),X=X0+x,d=rnd()*rnd()*170,y=wave(k,X)+d;if(y>nxt(X)-6)continue;F L=rr(40,150);vector<P2>p;for(int q=0;q<=6;q++){F xx=x+L*q/6,yy=wave(k,X0+xx)+d*(1+.1f*sinf(q));if(yy>nxt(X0+xx)-4)break;p.push_back({xx,yy});}F t=clampf(1-d/120);stroke(p,rr(2,5),mixv(c,rnd()<.5?WHITE:BLU,.25f+.6f*t*rnd()),.30f+.35f*t,0,1,.85f);}
  vector<P2>p;for(int x=-20;x<=2420;x+=12)p.push_back({(F)x,wave(k,X0+x)});stroke(p,6,WHITE,.72f,.1f,0,.9f);}}
static void arrow(vector<P2> p,V c){p=cr(p,10);stroke(p,7,c,.62f,.1f,0,.6f);P2 e=p.back(),b=p[p.size()-6];F a=atan2f(e.y-b.y,e.x-b.x);for(int s=-1;s<=1;s+=2)stroke({e,{e.x-46*cosf(a+s*.5f),e.y-46*sinf(a+s*.5f)}},7,c,.62f,.1f,0,.6f);}
int main(int ac,char**av){for(int l=0;l<6;l++){if(ac>1&&atoi(av[1])!=l)continue;char n[64];sprintf(n,"assets/land%d.bin",l);FILE*f=fopen(n,"wb");w16(f,SC);kind=l;for(int s=0;s<SC;s++){Rec r;rec=&r;fresh(1200,540);rng.seed(50+l*10+s);F W=2400,X0=s*W;cam=Cam();cam.f=960;cam.cx=600;cam.p={0,4,-16};cam.cy=216;F span=0;
  // each screen looks straight ahead from its own place; far hills join because the seam falls on the same rays
  cam.p.x=0;F off=(s-1)*1200.f; cam.cx=600-off;
  if(l==0){seed_=3;pal={TEA,BLU,WHITE,VIO};terrain(0);hills(.62f,1);if(s==0)compass(1370,150,66);if(s==1){glow(620,170,240,CREAM,.2f);for(int k=0;k<5;k++)circle(620,170,34+k*17,2.6f,k%2?ORA:CREAM,.5f,.75f);for(int k=0;k<26;k++){F a=k*6.2832f/26;stroke({{620+38*cosf(a),170+38*sinf(a)},{620+(100+6*sinf(k*2.f))*cosf(a+.25f),170+(100+6*sinf(k*2.f))*sinf(a+.25f)}},3,CREAM,.5f);}}}
  if(l==1){music(X0);}
  if(l==2){for(int k=0;k<3;k++)cloud(0,0,0,1);F cw=20;fresh(1200,540);cam.p={0,0,-20};cam.f=2400;cam.cx=600;cam.cy=270;F cl[3][3][3]={{{-6.2f,3.1f,.8f},{1.2f,2.6f,1.1f},{8,3.4f,.6f}},{{-4.5f,3.3f,.62f},{2.8f,2.9f,.95f},{8.5f,2.5f,.7f}},{{-7.5f,2.6f,.95f},{-.5f,3.4f,.6f},{6,2.7f,1.05f}}};for(int k=0;k<3;k++)cloud(cl[s][k][0],cl[s][k][1],cl[s][k][2],s*7+k+3);
   hatch(5,5,[](F t){return t<.4f?mixv(DVI,DBL,t/.4f):t<.7f?mixv(DBL,BLU,(t-.4f)/.3f):mixv(BLU,WHITE,clampf((t-.7f)/.25f));},.55f,.62f,1.15f,1.5f,0);outline(5,5,3.6f,.6f,.5f,WHITE,.8f);sea(X0);
   if(s==1){arrow({{420,560},{330,430},{380,290}},CREAM);arrow({{1980,340},{2060,420},{2040,540}},BLU);}if(s==0)for(int k=0;k<70;k++){F x=1180+rr(0,420),y=360+rr(0,170);stroke({{x,y},{x-14,y+44}},3,BLU,.55f);}}
  if(l==3){seed_=5;pal={DBL,VIO,TEA,TEA};for(int k=0;k<230;k++){F x=rr(0,W),y=rr(0,640);stroke({{x-1.5f,y},{x+1.5f,y+.6f}},rr(2,5),rnd()<.2?YEL:WHITE,.95f,.5f,0,rr(.4,1));}
   {P2 c{1830-X0+2400,1450};for(F R:{560.f,860.f,1160.f,1460.f,1760.f,2200.f,2700.f}){vector<P2>o;for(int k=0;k<=220;k++){F t=3.1416f+k*3.1416f/220;P2 z{c.x+R*cosf(t)*1.4f,c.y+R*sinf(t)};if(z.x>-30&&z.x<2430&&z.y>-20)o.push_back(z);else{stroke(o,2.4f,BLU,.42f,0,0,.6f);o.clear();}}stroke(o,2.4f,BLU,.42f,0,0,.6f);}}
   auto con=[&](vector<P2> h,vector<pair<int,int>> ln,V c){for(auto&l:ln){P2 a=h[l.first],b=h[l.second];F L=hypotf(b.x-a.x,b.y-a.y);for(F d=18;d<L-14;d+=24){F t=d/L,u=(d+13)/L;stroke({{mixf(a.x,b.x,t),mixf(a.y,b.y,t)},{mixf(a.x,b.x,u),mixf(a.y,b.y,u)}},4,c,.7f,0,0,.75f);}}for(auto&p:h)star(p.x,p.y,15,WHITE);};
   if(s==0){F mx=420,my=215,R=118;glow(mx,my,300,CREAM,.36f);powder([&](int x,int y,V&c){F u=(x*2-mx)/R,v=(y*2-my)/R,d=u*u+v*v;if(d>1)return 0.f;F z=sqrtf(1-d),t=clampf(-u*.72f-v*.35f+z*.38f)*(.62f+.75f*fbm(x*.044f+9,y*.044f+3,4));c=mixv(VIO,CREAM,clampf(t*1.7f));return .10f+.9f*sst(.1f,.75f,t);},6);circle(mx,my,R,3.5f,WHITE,.7f);for(int k=0;k<110;k++){F a=rr(1.9,4.4),q=rr(.3,.92)*R,w=rr(.1,.3);vector<P2>p;for(int i=0;i<7;i++)p.push_back({mx+q*cosf(a+w*i/7),my+q*sinf(a+w*i/7)});stroke(p,rr(2.5,5),WHITE,.36f);}
    con({{1640,330},{1700,215},{1840,150},{2000,165},{2130,235},{2215,250},{2290,165},{2345,275},{2205,300},{2080,365},{1930,410},{1770,405}},{{0,1},{1,2},{2,3},{3,4},{4,5},{5,6},{5,7},{7,8},{8,9},{9,10},{10,11},{11,0}},YEL);}
   if(s==1)con({{700,140},{830,190},{940,170},{1050,230},{1010,340},{1150,360},{1180,240}},{{0,1},{1,2},{2,3},{3,4},{4,5},{5,6},{6,3}},YEL);
   if(s==2){con({{1200,300},{1330,220},{1460,260},{1420,380},{1290,400}},{{0,1},{1,2},{2,3},{3,4},{4,0},{0,2}},YEL);con({{500,120},{590,250},{700,130},{810,260},{910,140}},{{0,1},{1,2},{2,3},{3,4}},YEL);}
   fresh(1200,540);cam.p={0,4,-16};cam.f=960;cam.cx=600-off;cam.cy=216;terrain(0);hills(.7f,.8f);}
  if(l==4){pal={VIO,BLU,CREAM,DBL};terrain(0);hills(.7f,.75f);
   auto ax=[&](F x){stroke({{x,60},{x,620}},4,WHITE,.55f,.1f,.2f,.8f);for(int k=0;k<7;k++)stroke({{x-9,100+k*70.f},{x+9,100+k*70.f}},3,WHITE,.55f);stroke({{x-13,84},{x,56},{x+13,84}},4,WHITE,.6f,.1f,0,.8f);};if(s!=1)ax(s==0?170:2260);
   if(s==1){F cx=1200,cy=190,R=130;circle(cx,cy,R,3.5f,WHITE,.6f,.85f);vector<P2>t;for(int k=0;k<6;k++){F a=-1.5708f+k*1.0472f;t.push_back({cx+R*cosf(a),cy+R*sinf(a)});}t.push_back(t[0]);stroke(t,3.5f,YEL,.6f,0,0,.85f);for(int k=0;k<5;k++){F a=-1.5708f+k*1.2566f,b=a+1.2566f;stroke({{cx+R*cosf(a),cy+R*sinf(a)},{cx+R*cosf(b),cy+R*sinf(b)}},2.6f,BLU,.55f,0,0,.7f);}}
   if(s==0){F x=760,y=300,r=62;for(int k=0;k<3;k++){}stroke({{x,y},{x+4*r,y},{x+4*r,y-3*r},{x,y}},4,CREAM,.6f,0,0,.85f);for(int k=0;k<12;k++)stroke({{x+4*r-(k+1)*18.f,y-4},{x+4*r-4,y-3*r*(k+1)*18/(4*r)}},2.6f,YEL,.45f,0,1,.6f);}
   if(s==2){F x=700,y=260;vector<P2>p;for(int k=0;k<260;k++){F a=k*.09f,q=3.2f*expf(.155f*a)*.55f;p.push_back({x+q*cosf(a),y+q*sinf(a)});}stroke(p,4,YEL,.6f,0,0,.85f);}}
  if(l==5){for(int k=0;k<9;k++){F x=rr(0,2400),y=rr(100,700);vector<P2>p;for(int i=0;i<8;i++)p.push_back({x+i*rr(50,80),y+40*sinf(i*.5f+k)});V c[]={VIO,TEA,BLU,PNK,CREAM};for(int q=0;q<8;q++){auto z=p;for(auto&w:z)w.y+=q*9;stroke(z,rr(10,22),c[k%5],.30f,.7f,1,.20f);}}
   for(int k=0;k<46;k++){F x=rr(0,2400),y=rr(60,800);F w=rr(60,300);stroke({{x,y},{x+w,y+rr(-20,20)}},rr(14,34),WHITE,.25f,.8f,1,.10f);}}
  printf("land %d screen %d: %zu strokes, %zu grids\n",l,s,r.marks.size(),r.grids.size());writeRec(f,r);}
 fclose(f);}}
