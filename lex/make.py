from pathlib import Path
import re,math
known=set()
for line in open('sc.txt'):
 a=line.split()
 if len(a)==3:known.add(tuple(a[:2]))
words={}
for name,size in [('base',16609293),('ext',11923708)]:
 f=Path(name+'.yaml')
 assert f.stat().st_size==size,f
 for line in f.open():
  a=line.rstrip().split('\t')
  if len(a)<3:continue
  word,py,freq=a[:3]
  if not freq.isdigit() or not re.fullmatch('[一-鿿]{2,14}',word) or not re.fullmatch('[a-z]+( [a-z]+)+',py) or len(py.split())!=len(word):continue
  key=word,py.replace(' ',"'")
  if len(set(word))==1 or re.fullmatch(r"(.{2,})\1{2,}",word):continue
  if key in known:continue
  weight=int(freq)
  if name=='base' and weight<100:continue
  if name=='ext' and len(word)<4 and weight<=100:continue
  score=min(0.,max(-1.9,math.log10(max(1,weight))-3.7))
  words[key]=max(words.get(key,-2),score)
for line in open('extra.txt'):
 key=tuple(line.split())
 if key not in known:words[key]=0.0
with open('p26.txt' ,'w') as o:
 for (w,p),score in sorted(words.items()):print(w,p,round(score,2),file=o)
print(len(known),len(words))
