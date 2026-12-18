// SPDX-License-Identifier: LGPL-2.1-or-later
// arm64 Linux evdev ABI. No paths, commands or coordinates accepted from clients.
typedef long i64;
struct event {i64 sec,us; unsigned short type,code;int value;};
struct axis {int v,min,max,fuzz,flat,res;};
struct pollfd {int fd;short events,revents;};
extern int open(const char*,int,...),close(int),ioctl(int,unsigned,...),poll(struct pollfd*,unsigned long,int);
extern long read(int,void*,unsigned long);
extern int strcmp(const char*,const char*),snprintf(char*,unsigned long,const char*,...);
#define JNI(name) __attribute__((visibility("default"))) int Java_org_fcitx_fcitx5_android_core_PadService_##name
static int fd=-1,slot,down,bad,sx,sy,dxPeak,dyPeak,lift;
static struct axis x,y;
static long start;
static int clippedTest;
static int absval(int a){return a<0?-a:a;}
static void release(void){if(fd>=0){ioctl(fd,0x40044590,0);close(fd);fd=-1;}}
JNI(acquire)(void* env,void* cls,int test){
 release();
 for(int i=0;i<64;i++){
  char path[48],name[64]={0};
  snprintf(path,sizeof(path),"/dev/input/event%d",i);
  int f=open(path,0x80000|0x800);if(f<0)continue;
  if(ioctl(f,0x80404506,name)<=0||strcmp(name,"touch_kbd")){close(f);continue;}
  struct axis track;
  unsigned char keys[96]={0};
  if(ioctl(f,0x80184575,&x)<0||ioctl(f,0x80184576,&y)<0||ioctl(f,0x80184579,&track)<0||
     x.min||y.min||x.max!=3232||y.max!=906||ioctl(f,0x80604521,keys)<0){close(f);return -2;}
  int native=1;for(int k=59;k<=65;k++)if(!(keys[k/8]&(1<<(k%8))))native=0;
  clippedTest=test&&native;
  if(!test&&native){close(f);return -3;}
  int ids[6]={57,-1,-1,-1,-1,-1},xs[6]={53},ys[6]={54};
  if(ioctl(f,0x8018450a,ids)<0||ioctl(f,0x8018450a,xs)<0||ioctl(f,0x8018450a,ys)<0){close(f);return -2;}
  for(int j=1;j<=5;j++)if(ids[j]>=0){close(f);return -4;}
  x.v=xs[1];y.v=ys[1];
  if(ioctl(f,0x40044590,1)<0){close(f);return -10;}
  fd=f;slot=down=bad=lift=0;return 1;
 }
 return -1;
}
static int feed(struct event e){
 if(e.type==0&&e.code==3)return -5;
 if(e.type==1&&e.code>=103&&e.code<=108&&e.value==1)return -6;
 if(e.type==3){
  if(e.code==47)slot=e.value;
  if(slot){bad=1;return 0;}
  if(e.code==57){
   if(e.value>=0){bad=down;down=1;lift=0;sx=-1;dxPeak=dyPeak=0;start=e.sec*1000+e.us/1000;}
   else lift=1;
  }
  if(e.code==53)x.v=e.value;
  if(e.code==54)y.v=e.value;
 }
 if(e.type||e.code||!down)return 0;
 if(sx<0){sx=x.v;sy=y.v;}
 int dx=x.v-sx,dy=sy-y.v;
 if(absval(dx)>dxPeak)dxPeak=absval(dx);
 if(absval(dy)>dyPeak)dyPeak=absval(dy);
 if(!lift)return 0;
 down=lift=0;
 long dt=e.sec*1000+e.us/1000-start;
 if(bad||sx<0||sx>3232||sy<0||sy>906)return 12;
 if(dt<36)return 13;
 if(dt>900)return 14;
 // The WP scroll path clamps both edges and applies vertical gain.
 // Only approximate these thresholds for the diagnostic, never for real picks.
 if(clippedTest&&dy>=240&&dxPeak<=404&&dt<=850){
  if(sx==808)return 1;
  if(sx==2424)return 5;
  return 1+sx*5/3233;
 }
 if(dy>=435&&dxPeak<=404&&dt<=850)return 1+sx*5/3233;
 if(absval(dx)>=500&&dyPeak<=220)return dx<0?6:7;
 if(dxPeak>404)return 15;
 if(dy<=0)return 16;
 if(dt>850)return 14;
 return 9;
}
JNI(next)(void* env,void* cls){
 if(fd<0)return -1;
 struct pollfd p={fd,1,0};
 int n=poll(&p,1,120);
 if(!n)return 0;
 if(n<0||p.revents!=1)return -5;
 struct event e;
 for(int i=0;i<64&&read(fd,&e,sizeof(e))==sizeof(e);i++){
  int v=feed(e);if(v)return v;
 }
 return 0;
}
JNI(finish)(void* env,void* cls){release();return 0;}
