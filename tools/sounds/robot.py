# Sounds of the theme "Robot" (French house homage, all tunes our own).
# robot-sesleri.py <numpy dir> <out dir> <res/raw of the app> <claps dir> <name,name,...>
import sys,wave,os,re,subprocess,math
PY,OUT,A,CL,want=sys.argv[1:6]; sys.path.insert(0,PY); os.makedirs(OUT,exist_ok=True)
import numpy as np
R=44100; TAU=2*np.pi; rnd=np.random.default_rng(5); cache={}
def load(f):
    if f not in cache:
        raw=subprocess.run(['ffmpeg','-nostdin','-v','error','-i',f,'-ac','1','-ar',str(R),'-f','f32le','-'],capture_output=True).stdout
        a=np.frombuffer(raw,'<f4').astype(float); cache[f]=a/max(1e-9,np.abs(a).max())
    return cache[f]
hz=lambda m:440*2**((np.asarray(m,float)-69)/12)
def eq(x,fn):
    n=len(x)+2048; X=np.fft.rfft(x,n); return np.fft.irfft(X*fn(np.maximum(np.fft.rfftfreq(n,1/R),1)),n)[:len(x)]
lp=lambda x,fc,n=2:eq(x,lambda f:1/(1+(f/fc)**2)**(n/2))
hp=lambda x,fc,n=2:eq(x,lambda f:((f/fc)**2/(1+(f/fc)**2))**(n/2))
bell=lambda x,fc,w,db:eq(x,lambda f:1+(10**(db/20)-1)*np.exp(-(np.log2(f/fc)/w)**2))
def moving(x,H):
    """a filter that changes with time: H(freqs, seconds of each frame) -> gains"""
    N,h=1024,256; y=np.concatenate([np.zeros(N),x,np.zeros(2*N)]); k=(len(y)-N)//h; w=np.hanning(N+1)[:N]
    F=np.fft.rfft(np.lib.stride_tricks.sliding_window_view(y,N)[::h][:k]*w,axis=1); t=(np.arange(k)*h-N/2)/R
    z=np.fft.irfft(F*H(np.maximum(np.fft.rfftfreq(N,1/R),1)[None,:],t),N,axis=1)*w; o=np.zeros(len(y)+N)
    for j in range(4):
        q=z[j::4]; o[j*h:j*h+q.size]+=q.ravel()
    return o[N:N+len(x)]/1.5
def reso(fc,q=1.2):
    """low pass whose edge moves; fc: seconds -> Hz"""
    def H(f,t): r=f/np.maximum(fc(t),30)[:,None]; return 1/np.sqrt((1-r*r)**2+(r/q)**2)/np.sqrt(1+(r*.7)**2)
    return H
def saw(f,ph=0.):
    d=np.asarray(f)/R; p=(np.cumsum(d)+ph)%1; y=2*p-1; a=p<d; u=p[a]/d[a]; y[a]-=2*u-u*u-1; a=p>1-d; u=(p[a]-1)/d[a]; y[a]-=u*u+2*u+1; return y
def env(n,a,r): t=np.arange(n)/R; return np.minimum(1,t/a)*np.minimum(1,(n/R-t)/r)
sec=lambda d:np.arange(int(d*R))/R
# ---- instruments
def string(m,d,bright,pos,dec,mute=1.):
    """a plucked electric string: harmonics that die the faster the higher they are"""
    t=sec(d); f=hz(m); y=np.zeros(len(t))
    for k in range(1,int(min(60,9000/f))+1):
        fk=f*k*math.sqrt(1+.00006*k*k); y+=np.sin(TAU*fk*t+k*k*.3)*math.sin(math.pi*k*pos)/k*math.exp(-k*f/bright)*np.exp(-t/(dec/(1+k*.16)*mute))
    y*=np.minimum(1,t/.0015); q=int(min(.02,d*.3)*R); y[-q:]*=np.linspace(1,0,q); return y
def bass(m,d,pop=False):
    y=string(m,d,2600 if pop else 1300,.21,.75); y=y/np.abs(y).max(); n=len(y); y+=.10*lp(rnd.normal(0,1,n),2200)*np.exp(-np.arange(n)/(.006*R)); return lp(np.tanh(1.6*y),3200)*.8
def chic(ms,d,mute=1.):
    """a clean funk guitar stroke over a few strings"""
    n=int((d+.04)*R); y=np.zeros(n)
    for i,m in enumerate(ms): x=string(m,d,3800,.13,.5,mute); o=int(i*.0045*R); y[o:o+len(x)]+=x
    return bell(hp(lp(np.tanh(y*.8),4200),320),1500,.8,3)
def rhodes(m,d,v=.7):
    t=sec(d); f=hz(m); y=np.sin(TAU*f*t+v*1.5*np.exp(-t/.5)*np.sin(TAU*f*t))+.16*v*np.exp(-t/.09)*np.sin(TAU*f*7.0*t)*(f<500)
    y+=.25*np.exp(-t/.8)*np.sin(TAU*f*2*t); y=y*np.exp(-t/(1.5*(220/f)**.35))*np.minimum(1,t/.003); q=int(min(.09,d*.3)*R); y[-q:]*=np.linspace(1,0,q); return y*.6
def strings(m,d,a=.06,r=.18,slide=0):
    n=int((d+r)*R); t=np.arange(n)/R; y=np.zeros(n)
    for i in range(6): y+=saw(hz(m+slide*np.exp(-t/.05)+.09*(i-2.5)/2.5+.07*np.sin(TAU*(4.6+.23*i)*t+i)),i*.17)
    return hp(lp(y*env(n,a,r)/6,3400),220)
def brass(m,d,peak=2600):
    n=int(d*R); t=np.arange(n)/R; y=sum(saw(hz(m+c-.25*np.exp(-t/.03)),c+.3) for c in(-.07,0,.08))/3; return moving(y,reso(lambda s:250+(peak-250)*np.minimum(1,np.maximum(s,0)/.04)*np.exp(-np.maximum(s-.04,0)/.35),1.1))*env(n,.012,.06)
def kick(v=1.): t=sec(.34); return np.tanh(1.7*np.sin(TAU*(48*t+ (150*.028)*(1-np.exp(-t/.028))))*np.exp(-t/.13))*np.minimum(1,(.34-t)/.05)*v+.12*lp(rnd.normal(0,1,len(t)),3000)*np.exp(-t/.004)
def snare(): t=sec(.24); return .7*np.sin(TAU*(178*t+1.2*(1-np.exp(-t/.02))))*np.exp(-t/.06)+.55*lp(hp(rnd.normal(0,1,len(t)),700),6500)*np.exp(-t/.07)
def hat(op=False): d=.2 if op else .06; t=sec(d); return lp(hp(rnd.normal(0,1,len(t)),5200,4),9500)*np.exp(-t/(d*.32))
def clap(): x=load(f'{CL}/Clap_rr{rnd.integers(1,7)}.wav'); i=max(0,int(np.argmax(np.abs(x)>.08))-60); x=x[i:i+int(.24*R)]; return lp(x*np.linspace(1,0,len(x))**1.3,6500)
def tom(f): t=sec(.4); return np.sin(TAU*(f*t+f*.03*(1-np.exp(-t/.05))))*np.exp(-t/.12)
def rim(p=1.): t=sec(.09); return (np.sin(TAU*430*p*t)+.6*np.sin(TAU*735*p*t))*np.exp(-t/.013)
V={'a':(740,1180,2600),'o':(450,820,2500),'u':(330,760,2350),'e':(470,1850,2600),'i':(290,2200,2950),'w':(420,1450,2300),'-':(500,1000,2500)}
def talk(line,g=1,voices=(0,),wide=.05,at=.045):
    """the robot sings: [(midi, start, length, vowels)], '-' in front of a vowel = said with a k"""
    end=max(a+l for _,a,l,_ in line)+.12; n=int(end*R); t=np.arange(n)/R; pm=np.zeros(n); am=np.zeros(n); keys=[]; ks=[]; last=None
    for m,a,l,v in line:
        i,j=int(a*R),int((a+l)*R); u=np.arange(n-i)/R; pm[i:]=m if last is None else m+(last-m)*np.exp(-u/.028); last=m
        e=env(j-i,.014,min(.07,l*.35)); am[i:j]=np.maximum(am[i:j],e); w=v.replace('-','')
        for q,c in enumerate(w): keys.append((a+l*(q+.1)/len(w) if q else a,c));
        if v[0]=='-': ks.append(a)
    pm[:int(line[0][1]*R)]=line[0][0]; pm+=.10*np.sin(TAU*5.2*t); y=np.zeros(n)
    for c in voices:
        for s in(-wide,wide): y+=saw(hz(pm+c+s),.31*c+s)
    y=y*am/(2*len(voices)); y+=.012*rnd.normal(0,1,n)*am
    def H(f,s):
        kt=np.array([k[0] for k in keys]); T=np.zeros((len(s),3))
        for q in range(3):
            val=np.array([V[k[1]][q] for k in keys],float); cur=np.full(len(s),val[0])
            for i in range(1,len(kt)): cur+=(val[i]-val[i-1])/(1+np.exp(-(s-kt[i])/(at*.35)))
            T[:,q]=cur
        return sum(G/np.sqrt(1+((f-T[:,q:q+1])/(b*.5))**2) for q,(G,b) in enumerate(((1,120),(.8,150),(.32,240))))+.015
    z=moving(y,H)
    for a in ks:
        i=max(0,int((a-.03)*R)); b=rnd.normal(0,1,int(.03*R))*np.exp(-np.arange(int(.03*R))/(.008*R)); z[i:i+len(b)]+=bell(hp(lp(b,2600),900),1700,.4,6)[:len(z)-i]*.16
    return lp(hp(z,140),5200)*g
def okey(m,m2=None,l=.42,**k): return talk([(m,0,.17,'o'),(m2 or m,.25,l,'-ei')],**k)
def crackle(d,dens=9,g=1.):
    n=int(d*R); y=np.zeros(n); q=rnd.integers(0,n,int(d*dens)); y[q]=rnd.normal(0,1,len(q))*rnd.random(len(q))**3; return lp(hp(y,500),3600)*g*3
def stop(x,at,d):
    """the record is held back until it stands"""
    n=int(d*R); i=int(at*R); u=np.arange(n)/n; pos=i+np.cumsum((1-u)**1.4); out=[]
    for c in x: y=np.interp(pos,np.arange(len(c)),c,right=0)*np.minimum(1,(1-u)/.12); z=np.zeros(len(c)); z[:i]=c[:i]; j=min(n,len(c)-i); z[i:i+j]=y[:j]; out.append(z)
    return np.array(out)
def small(x,k=1.):
    """balance for the small speaker of a phone: less bottom, more middle, some air"""
    return eq(x,lambda f:10**(k*(-7/(1+(f/170)**4)+6*np.exp(-(np.log2(f/1300)/1.25)**2)+11/(1+(2600/f)**3))/20))
class Mix:
    def __init__(s,d): s.n=int(d*R); s.b={k:np.zeros((2,s.n)) for k in('mus','dry','wet')}; s.k=[]
    def add(s,x,t,g,pan=0,bus='mus',wet=0):
        o=int(max(0,t)*R); n=min(len(x),s.n-o)
        if n<=0: return
        q=(pan+1)*math.pi/4; l,r=x[:n]*g*math.cos(q),x[:n]*g*math.sin(q); s.b[bus][0,o:o+n]+=l; s.b[bus][1,o:o+n]+=r
        if wet: s.b['wet'][0,o:o+n]+=l*wet; s.b['wet'][1,o:o+n]+=r*wet
    def kick(s,t,g=.8): s.add(kick(),t,g,0,'dry'); s.k.append(t)
    def keys(s,ms,t,d,g,v=.7,roll=0,wet=.3):
        for i,m in enumerate(ms): s.add(rhodes(m,d,v),t+i*roll,g,-.35+.7*i/max(1,len(ms)-1),'mus',wet)
    def pad(s,ms,t,d,g,a=.06,slide=0,wet=.4):
        for i,m in enumerate(ms): s.add(strings(m,d,a,.2,slide),t,g,(-.5,.5,-.2,.25)[i%4],'mus',wet)
    def done(s,wet=.8,pump=.5,sec_=1.1,sweep=None):
        t=np.arange(s.n)/R; p=np.ones(s.n)
        for a in s.k: i=int(a*R); j=min(s.n,i+int(.5*R)); u=np.arange(j-i)/R; p[i:j]=np.minimum(p[i:j],1-pump*np.exp(-u/.11)*np.minimum(1,u/.004))
        n=int(sec_*R); m=s.b['mus']
        for c in(0,1):
            h=np.random.default_rng(70+c).normal(0,1,n)*np.exp(-np.arange(n)/(sec_*.2*R)); h[:int(.014*R)]=0; h=lp(hp(h,250),3000); h/=np.sqrt((h**2).sum()); L=s.n+n; m[c]+=wet*np.fft.irfft(np.fft.rfft(s.b['wet'][c],L)*np.fft.rfft(h,L),L)[:s.n]
        m=m*p; y=m+s.b['dry']
        if sweep: y=np.array([moving(c,reso(sweep,1.5)) for c in m])+s.b['dry']
        return y
# ---- the tunes. Notes: 60 = middle C
def beat(x,t,e,bars,g=.75,hats=.12,claps=.55,fill=False):
    for b in range(bars*4):
        u=t+b*4*e; x.kick(u,g)
        if b%2: x.add(clap(),u,claps,.1,'dry',.25); x.add(snare(),u,claps*.45,0,'dry')
        x.add(hat(True),u+2*e,hats*1.7,.25,'dry'); x.add(hat(),u+e,hats*.9,-.2,'dry'); x.add(hat(),u+3*e,hats*1.1,-.2,'dry')
def line(x,t,e,ns,g):
    """bass: (sixteenth, midi, length)"""
    for a,m,l in ns: x.add(bass(m,l*e*.92,m>=45),t+a*e,g*(.8 if m>=45 else 1))
def disco(root,up=None): r,o=root,root+12; u=up or root+7; return [(0,r,2),(2,o,1),(3,r,1),(4,r,1.5),(6,o,1),(7,u,1),(8,r,2),(10,o,1),(11,r,1),(12,u,1.5),(14,o,1),(15,u,1)]
def gamewin():                             # the filter opens on a disco band
    e=.125; x=Mix(5.6); t=.03; C=[((64,67,69,72),41),((62,67,71,74),43),((64,67,72,76),45),((66,69,72,74),38)]
    beat(x,t,e,2,.8)
    for i,(c,r) in enumerate(C):
        u=t+i*8*e; line(x,u,e,disco(r)[:6] ,.62)
        x.keys(c,u,.5,.13); x.keys(c,u+3*e,.3,.12); x.keys(c,u+6*e,.25,.11); x.pad([m+12 for m in c[-2:]],u,7*e,.15,.05,-2 if i else 0)
        for a in(2,3,5,7): x.add(chic(c[1:],.09 if a!=5 else .2,.5),u+a*e,.2,.4)
    for a,m in((16,81),(17,79),(18,76),(20,79),(22,81),(24,84),(26,81),(28,79),(30,81)): x.add(strings(m,1.4*e,.02,.12),t+a*e,.2,-.2,'mus',.4)
    T=t+32*e
    for q,c,r in((0,(65,69,72,76),41),(3,(67,71,74,79),43),(6,(67,72,76,79),36)):
        l=1.05 if q==6 else .26; x.kick(T+q*e,.85); x.add(clap(),T+q*e,.38,0,'dry',.4); x.pad([m+(12 if q==6 else 0) for m in c],T+q*e,l*.8,.15,.015); x.add(bass(r+(0 if q<6 else 0),l),T+q*e,.7)
        for i,m in enumerate(c): x.add(brass(m,l,3000),T+q*e,.15,-.4+.25*i,'mus',.4)
    x.add(okey(60,67,.5,voices=(0,4,7)),T+6*e-.0,1.0,0,'mus',.45); x.keys((60,64,67,71,74),T+6*e,1.1,.12,.8,.02)
    return x.done(.8,.45,1.1,lambda s:np.where(s<2.0,320*2**(np.clip(s,0,2)*2.55),11000+0*s))
def gamewin2():                            # the robot sings over slap bass and guitar
    e=.139; x=Mix(5.7); t=.03; beat(x,t,e,2,.75,.1)
    B=[(0,38,1.6),(3,38,.8),(4,50,.8),(6,45,.8),(7,48,.8),(8,43,1.6),(11,43,.8),(12,55,.8),(13,53,.8),(14,50,.8),(15,47,.8),(16,36,1.6),(19,36,.8),(20,48,.8),(22,43,.8),(23,47,.8),(24,45,1.6),(26,57,.8),(27,45,.8),(28,43,1),(30,40,1)]
    line(x,t,e,B,.75)
    for i,c in enumerate(((65,69,72,76),(65,69,71,76),(64,67,71,74),(67,69,72,76))):
        u=t+i*8*e; x.keys(c,u,.9,.12)
        for a,d in((2,.07),(3,.18),(6,.07),(7,.07)): x.add(chic(c[1:],d,.5),u+a*e,.22,.45)
    M=[(74,0,2.6,'wa'),(72,3,1,'a'),(69,4,1.8,'o'),(72,6,1.8,'wa'),(71,8,2.4,'e'),(74,11,1,'e'),(76,12,3.4,'ia'),(79,16,2.4,'wa'),(76,19,1,'a'),(74,20,1.8,'o'),(71,22,1.8,'wa'),(72,24,1.6,'e'),(74,26,1.6,'e'),(76,28,3.6,'oa')]
    x.add(talk([(m-12,t+a*e,l*e,v) for m,a,l,v in M],voices=(0,12)),0,.95,-.05,'mus',.35); T=t+32*e
    for a,f in((-2,150),(-1.5,150),(-1,110),(-.5,85)): x.add(tom(f),T+a*e*1.0,.35,a/3,'dry')
    x.kick(T,.9); x.add(clap(),T,.4,0,'dry',.4); x.add(bass(38,1.0),T,.7); x.keys((62,65,69,72,76),T,1.1,.13,.8,.012); x.add(chic((69,72,76,81),.7),T,.28,.4,'mus',.4); x.add(talk([(62,0,.9,'wai')],voices=(0,3,7,10)),T,1.0,0,'mus',.5)
    return x.done(.8,.4)
def handwin():
    e=.125; x=Mix(3.1); t=.03; beat(x,t,e,1,.75,.1)
    for i,(c,r) in enumerate((((64,67,69,72),41),((62,67,71,74),43))):
        u=t+i*8*e; line(x,u,e,disco(r)[:6],.62); x.keys(c,u,.4,.13); x.keys(c,u+3*e,.3,.12)
        for a in(2,3,5,7): x.add(chic(c[1:],.09 if a!=5 else .2,.5),u+a*e,.2,.4)
        for i2,m in enumerate(c[1:]): x.add(brass(m,.22),u+6*e,.14,-.3+.3*i2,'mus',.3)
    T=t+16*e; x.kick(T,.85); x.add(clap(),T,.35,0,'dry',.4); x.add(bass(36,.8),T,.7); x.pad((67,72,76,79),T,.75,.13,.015); x.keys((60,64,67,71,74),T,.95,.13,.8,.015); x.add(talk([(60,0,.7,'wai')],voices=(0,4,7)),T,.9,0,'mus',.4)
    return x.done(.8,.4)
def handlose():                            # the record is stopped by hand
    e=.139; x=Mix(3.8); t=.03; beat(x,t,e,2,.7,.08)
    for i,(c,r) in enumerate((((65,69,72,76),38),((65,68,71,74),43),((63,67,70,74),36),((63,67,70,74),36))): u=t+i*8*e; line(x,u,e,disco(r)[:6],.6); x.keys(c,u,.9,.16); x.keys(c,u+3*e,.4,.11)
    y=stop(x.done(.7,.4),1.15,1.1); z=Mix(3.8); z.add(talk([(58,0,.5,'o'),(55,.55,.35,'u'),(51,.95,.7,'ou')],voices=(0,)),1.95,.75,0,'mus',.6); z.add(crackle(1.5,8,.35),2.1,1,.1); z.add(bass(39,.9),2.92,.35); return y+z.done(.8)
def gamelose():                            # the lights go out one after another
    e=.158; x=Mix(5.1); t=.03
    for i,(c,r) in enumerate((((67,70,74,77),43),((65,68,72,75),41),((63,67,70,74),39),((62,65,68,72),38))): u=t+i*4*e; x.keys(c,u,.75,.17,.6,.012); x.add(bass(r,.55),u,.55); x.kick(u,.45); x.add(rim(),u+2*e,.18,.2,'dry',.4)
    u=t+16*e; x.keys((60,63,67,70),u,2.1,.17,.5,.03,.5); x.add(bass(36,1.6),u,.6); x.pad((55,60,63,67),t,16*e+1.2,.07,.6)
    x.add(talk([(67,0,.55,'wa'),(65,.63,.55,'o'),(63,1.26,.55,'e'),(62,1.9,.5,'o'),(60,2.53,1.1,'oau')],voices=(0,-12)),t,.75,0,'mus',.5)
    return stop(x.done(.8,.25,1.3),3.35,1.55)
def penalty():                             # two low, grumpy synth notes
    x=Mix(1.7)
    for a,m,l in((.02,39,.34),(.44,34,.95)):
        for c in(0,7,12): x.add(brass(m+c,l,1300),a,.5 if c<12 else .3,c/30-.15,'mus',.2)
        x.kick(a,.7)
    x.add(talk([(46,0,.33,'o'),(41,.42,.8,'ou')]),.02,.6,0,'mus',.2); return x.done(.7,.2)
def opened():
    x=Mix(1.75)
    for i,m in enumerate((57,60,64,67,71)): x.add(rhodes(m,.35),.02+i*.062,.24+.03*i,-.4+.2*i,'mus',.3); x.add(rim(),.02+i*.062,.05,0,'dry')
    T=.36; x.kick(T,.65); x.add(clap(),T,.26,0,'dry',.4); x.add(bass(41,.6),T,.55); x.keys((64,67,69,72,76),T,1.2,.16,.8,.01); x.add(chic((67,72,76),.09,.5),T,.2,.4); x.add(chic((67,72,76),.4),T+.19,.26,.4,'mus',.4); return x.done(.8,.25)
def bonus():
    x=Mix(1.9)
    for i,m in enumerate((60,64,67,71,72,76)): x.add(brass(m,.13,2200),.02+i*.075,.2,(-1)**i*.35,'mus',.4)
    x.add(bass(36,.3),.02,.5); x.add(bass(41,.7),.5,.6); x.kick(.5,.6); x.add(okey(64,67,.45,voices=(0,5,9)),.32-.07,1.0,0,'mus',.45); x.keys((65,69,72,76),.5,1.2,.13,.7,.01); return x.done(.8,.2)
def start():                               # the needle comes down, the filter opens
    e=.125; x=Mix(2.8); x.add(lp(rnd.normal(0,1,int(.09*R)),500)*np.exp(-np.arange(int(.09*R))/(.02*R)),.02,.6,0,'dry'); x.add(crackle(1.4,14,.5),.05,1,0,'dry'); t=.32
    for b in range(3): x.kick(t+b*4*e,.7)
    for i,c in enumerate(((65,69,72,76),(64,67,71,74))): x.keys(c,t+i*6*e,.7,.2); x.pad(c,t+i*6*e,.62,.12,.04)
    line(x,t,e,disco(38)[:8],.6)
    for a,f in((8,150),(9,150),(10,110),(11,85)): x.add(tom(f),t+a*e,.35,(a-9.5)/4,'dry')
    T=t+12*e; x.kick(T,.8); x.add(clap(),T,.3,0,'dry',.4); x.add(bass(45,.6),T,.6); x.keys((60,64,67,71,76),T,.9,.17,.8,.01); x.add(chic((67,72,76),.4),T,.28,.4,'mus',.4)
    return x.done(.8,.4,1.0,lambda s:np.where(s<1.8,300*2**(np.clip(s-.3,0,1.5)*3.2),9000+0*s))
def click(k):                              # a soft key of a mixing desk
    t=sec(.2); f=(150,164,140)[k]; y=np.sin(TAU*(f*t+1.1*(1-np.exp(-t/.008))))*np.exp(-t/.022)+1.1*lp(hp(rnd.normal(0,1,len(t)),600),1900)*np.exp(-t/.007); y+=.6*np.roll(lp(rnd.normal(0,1,len(t)),1300)*np.exp(-t/.007),int(.045*R))*(t>.045); return np.array([y,y])
def select(): x=Mix(.32); x.add(bass(45,.09),0,.6); x.add(bass(52,.2),.07,.7); x.add(rim(.8),0,.12); return x.done(0)
def tick(): t=sec(.2); y=rim(.95); z=np.zeros(len(t)); z[:len(y)]=y; z+=.35*np.sin(TAU*160*t)*np.exp(-t/.02); return np.array([z,z])
def warn():
    x=Mix(.6)
    for a in(0,.17): x.add(talk([(43,0,.1 if a==0 else .2,'u')]),a,.8); x.add(bass(43 if a==0 else 42,.13 if a==0 else .3),a,.5)
    return x.done(0)
def table(k): y=load(f'{A}/table{k}.ogg'); t=sec(.24); z=np.zeros(len(t)); m=min(len(y),len(z)); z[:m]=y[:m]*.8; z+=.3*np.sin(TAU*(105*t+.5*(1-np.exp(-t/.01))))*np.exp(-t/.035); return np.array([z,z])
def slam(k): y=load(f'{A}/slam{k}.ogg'); t=sec(.75); z=np.zeros(len(t)); m=min(len(y),len(z)); z[:m]=y[:m]*.75; q=kick(); z[:len(q)]+=.55*q; return np.array([z,z])
def club():                                # people in the next room, a record turning
    x=Mix(52); m=load(A+'/bg_murmur.ogg'); n=x.n; far=lp(hp(np.tile(m,2)[:n],110),950); x.add(far*env(n,3,3),0,.9,-.3); x.add(np.roll(far,int(17*R))*env(n,3,3),0,.7,.4)
    hum=lp(rnd.normal(0,1,n),130)*(1+.3*np.sin(TAU*np.arange(n)/R/13)); x.add(hum*env(n,3,3),0,.25); x.add(crackle(52,3,.05)*env(n,3,3),0,1,.1); return x.done(0)
def music():                               # 104 bpm, 28 bars, quiet: keys, bass, a sleepy robot
    e=60/104/4; bar=16*e; x=Mix(75); t=.1; sw=lambda a:t+a*e+(.012 if int(a)%2 else 0)
    C=[((65,69,72,76),38),((65,69,71,76),43),((64,67,71,74),36),((64,67,69,73),45)]
    def chords(b,g):
        c,r=C[b%4]; x.keys(c,t+b*bar,1.5,g,.45,.012,.4); x.keys(c,sw(b*16+7),.7,g*.7,.4,0,.4)
        if b%2: x.keys([m+12 for m in c[-2:]],sw(b*16+12),.6,g*.45,.4,.05,.5)
    def low(b,g):
        r=C[b%4][1]; n=C[(b+1)%4][1]
        line(x,t+b*bar,e,[(0,r,3),(3,r,1),(6,r+12,1.4),(8,r+7,2),(10,r+10 if b%4!=2 else r+11,1.2),(12,r,1.5),(14,n+(2 if n<43 else -2),1.6)],g)
    def drums(b,g):
        for q in range(4):
            u=t+b*bar+q*4*e; x.kick(u,g)
            if q%2: x.add(clap(),u,g*.32,.1,'dry',.3)
            x.add(hat(True),u+2*e,g*.10,.25,'dry'); x.add(hat(),u+3*e+.012,g*.07,-.25,'dry')
    for b in range(28):
        chords(b,.19)
        if 2<=b<26: low(b,.42)
        if 4<=b<26: drums(b,.40 if b not in(12,13) else .22)
        if 12<=b<24: x.pad([m+(12 if m<70 else 0) for m in C[b%4][0][:3]],t+b*bar,bar*.94,.045,.5)
        if 8<=b<12 or 20<=b<26:
            for a,d in((2,.07),(3,.16),(7,.07),(10,.07),(11,.16),(14,.07)): x.add(chic(C[b%4][0][1:],d,.5),sw(b*16+a),.10,.45,'mus',.3)
    S=[[(69,0,3,'wa'),(72,4,2,'a'),(74,6,5,'oa')],[(71,1,2,'e'),(69,3,1,'o'),(67,4,3,'wa'),(69,8,5,'ou')],[(67,0,3,'wa'),(71,4,2,'a'),(72,6,1.5,'e'),(71,8,5,'oa')],[(69,2,2,'e'),(67,4,2,'o'),(64,6,7,'wau')],
       [(76,0,4,'wa'),(74,4,2,'a'),(72,6,2,'o'),(74,9,4,'ea')],[(71,0,2,'wa'),(74,2,2,'e'),(76,4,6,'ia')],[(79,0,3,'wa'),(76,3,2,'a'),(74,6,2,'e'),(71,8,5,'oa')],[(73,0,2,'wa'),(71,2,2,'o'),(69,4,8,'wau')]]
    for k,ms in enumerate(S): x.add(talk([(m-12,.02+a*e,l*e*.95,v) for m,a,l,v in ms],voices=(0,12) if k>3 else (0,)),t+(12+k)*bar,.36,-.1,'mus',.6)
    for k in(20,22): x.add(okey(57,60,.4,voices=(0,3,7)),t+(k+1)*bar+8*e,.28,.3,'mus',.7)
    T=t+28*bar; x.keys((62,65,69,72,76),T,4.5,.19,.45,.05,.5); x.add(bass(38,2.5),T,.35); y=x.done(.9,.32,1.5); n=int((T+4.9)*R)
    s=np.arange(n)/R; return np.array([moving(c[:n],reso(lambda q:np.where(q<4*bar,700*2**(np.clip(q/bar,0,4)*.72),5200+0*q)*np.where(q>26*bar,2**(-np.clip((q-26*bar)/bar,0,2)*.8),1),.8)) for c in y])
LEVEL={'click':-8,'tick':-10,'select':-11,'warn':-7,'start':-6,'penalty':-5,'opened':-5,'bonus':-5,'handwin':-2.5,'handlose':-2,'gamewin':-1.5,'gamewin2':-1.5,'gamelose':-4}
def stat(f): o=subprocess.run(['ffmpeg','-nostdin','-hide_banner','-i',f,'-af','volumedetect','-f','null','-'],capture_output=True,text=True).stderr; return float(re.search(r'mean_volume: (\S+)',o)[1]),float(re.search(r'max_volume: (\S+)',o)[1])
for name in want.split(','):
    k=re.match(r'(click|table|slam)(\d)$',name); y=globals()[k[1]](int(k[2])-(k[1]=='click')) if k else globals()[name]()
    mono=bool(k) or name in('select','tick','warn'); long=name in('music','club'); y=np.array([hp(c,45) for c in y])
    if name!='club' and not (k and k[1]!='click'): y=np.array([small(c,.8 if name=='music' else 1) for c in y])
    q=int((.03 if mono else .35 if not long else 1.5)*R); y[:,-q:]*=np.linspace(1,0,q)
    if mono: y=y.mean(0,keepdims=True)
    y=y/np.abs(y).max()*.8; p=f'{OUT}/r_{name}'; w=wave.open(p+'_raw.wav','wb'); w.setnchannels(len(y)); w.setsampwidth(2); w.setframerate(R); w.writeframes((y.T*32767).astype('<i2').tobytes()); w.close()
    if long or (k and k[1] in('table','slam')):
        i=1 if name.startswith('slam') else 0; g=stat(A+('/bg_music.ogg' if name=='music' else '/bg_murmur.ogg' if long else f'/{name}.ogg'))[i]-stat(p+'_raw.wav')[i]; af=f'volume={g:.2f}dB,alimiter=limit=0.9:level=false'
    else:
        loud=name.startswith('gamewin') or name=='handwin'; c='acompressor=threshold=0.18:ratio=3:attack=6:release=110:makeup=2.0,' if loud else ''
        subprocess.run(['ffmpeg','-nostdin','-v','error','-y','-i',p+'_raw.wav','-af',c+'anull','-c:a','pcm_f32le',p+'_c.wav']); L=LEVEL[name if name in LEVEL else re.sub(r'\d$','',name)]
        af=c+f'volume={L-stat(p+"_c.wav")[1]+(3 if loud else 0):.2f}dB,alimiter=limit={max(10**(L/20),.0626):.3f}:level=false:attack=3:release=60'
    subprocess.run(['ffmpeg','-nostdin','-v','error','-y','-i',p+'_raw.wav','-af',af,'-ar','44100',p+'.wav'])
    subprocess.run(['ffmpeg','-nostdin','-v','error','-y','-i',p+'.wav','-c:a','libvorbis','-q:a','2' if long else '3',p+'.ogg']); subprocess.run(['ffmpeg','-nostdin','-v','error','-y','-i',p+'.wav','-c:a','libmp3lame','-q:a','6' if long else '4',p+'.mp3'])
    f=np.abs(np.fft.rfft(y.mean(0)))**2; fr=np.fft.rfftfreq(y.shape[1],1/R); T=f.sum(); E=[100*f[(fr>=a)&(fr<b)].sum()/T for a,b in((0,150),(150,600),(600,2000),(2000,5000),(5000,22050))]
    print(name,'%.2fs'%(y.shape[1]/R),'mean %.1f max %.1f'%stat(p+'.wav'),'bands',' '.join('%.0f'%v for v in E),os.path.getsize(p+'.ogg'),'B',flush=True)
