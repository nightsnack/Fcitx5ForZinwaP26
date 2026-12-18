#include "touch.c"
#include <assert.h>
extern int puts(const char*);
static int sample(int ms,int type,int code,int value){return feed((struct event){0,ms*1000,type,code,value});}
static int swipe(int a,int b,int c,int d,int ms,int multi){
 slot=down=bad=lift=0;
 sample(0,3,57,1);sample(0,3,53,a);sample(0,3,54,b);sample(0,0,0,0);
 if(multi){sample(20,3,47,1);sample(20,3,57,2);sample(20,3,47,0);}
 sample(ms,3,53,c);sample(ms,3,54,d);sample(ms,0,0,0);sample(ms,3,57,-1);return sample(ms,0,0,0);
}
int main(void){
 for(int i=0;i<=3232;i++){
  assert(swipe(i,810,i,110,550,0)==1+i*5/3233);
  assert(swipe(i,810,i,110,550,1)==12);
  assert(swipe(i,810,i,110,935,0)==14);
  assert(swipe(i,810,i,710,210,0)==9);
 }
 assert(swipe(2000,600,900,580,310,0)==6);
 assert(swipe(900,540,2000,580,310,0)==7);
 assert(sample(0,1,103,1)==-6);
 assert(sample(0,0,3,0)==-5);
 clippedTest=1;
 int mid[5]={808,1001,1616,2139,2424};
 for(int i=0;i<5;i++)assert(swipe(mid[i],680,mid[i],282,585,0)==i+1);
 puts("12941 checks passed");
}
