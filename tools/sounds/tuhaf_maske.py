# Sounds of the themes "Tuhaf" (t_: fists, brass and a growling air) and "Maske" (m_: acid jazz of the masked thieves). Homages in style only: all tunes are our own.
# tuhaf_maske.py t|m <numpy dir> <out dir> <res/raw of the app> <claps dir> <name,name,...> <samples dir>
# samples: single notes of VCSL and VSCO 2 CE (CC0), named <instrument>__<original name>, '#' written as 's'.
import sys,os,glob
P=sys.argv.pop(1); RAW=sys.argv.pop(6)
SRC=open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'robot.py'),encoding='utf-8').read(); HEAD,TAIL=SRC.split('\nLEVEL=')
exec(HEAD)                                  # instruments, filters and Mix
OCT={'ep':0,'or':0}; NOTE={'C':0,'D':2,'E':4,'F':5,'G':7,'A':9,'B':11}; BANK={}
def bank(p):
    if p not in BANK:
        l=[]
        for f in sorted(glob.glob(f'{RAW}/{p}__*.wav')):
            m=re.search(r'_([A-G])(s?)(\d)[_.]',os.path.basename(f)); l.append((NOTE[m[1]]+(m[2]=='s')+12*int(m[3])+12+OCT.get(p,12) if m else None,f))
        BANK[p]=l
    return BANK[p]
def raw(f,pre=.002):
    x=load(f); i=max(0,int(np.argmax(np.abs(x)>.05))-int(pre*R)); return x[i:]
def note(p,m,d,rel=.09,att=0,bend=None):
    """a recorded note at this pitch; bend: seconds -> semitones"""
    k,f=min(bank(p),key=lambda q:(abs(q[0]-m),q[1])); x=raw(f,.004); n=int((d+rel)*R); t=np.arange(n)/R
    s=(m-k)+(bend(t) if bend else 0*t); pos=np.cumsum(2**(s/12)); y=np.interp(pos,np.arange(len(x)),x,right=0); r=int(rel*R); y[-r:]*=np.linspace(1,0,r)**1.5
    if att: y*=np.minimum(1,t/att)
    b=y[:int(.5*R)]; return y/max(1e-6,np.abs(b).max() if p not in('sx','vn','va','or','tbv','tv') else np.abs(y).max())
def hit(p,pat='',d=.5,k=None):
    l=[f for _,f in bank(p) if re.search(pat,f)]; x=raw(l[rnd.integers(len(l)) if k is None else k]); n=min(len(x),int(d*R)); y=x[:n].copy(); q=int(min(.12,d*.4)*R); y[-q:]*=np.linspace(1,0,q); return y/np.abs(y).max()
def akick(): x=lp(hit('bd','v5',.3),900); y=np.zeros(int(.34*R)); y[:len(x)]=x; k=kick(); return y*.55+k*.6
def drums(x,t,e,bars,pat,g=1.,sw=0.):
    """pat: sixteenths of K kick, S snare, X cross stick, H hat, O open hat, T shaker; capitals louder than small letters"""
    for b in range(bars):
        for who,row in pat.items():
            for i,c in enumerate(row):
                if c in '.- ': continue
                u=t+(b*len(row)+i)*e+(sw*e if i%2 else 0); v=(1 if c.isupper() else .45)*g
                if who=='K': x.k.append(u); x.add(akick(),u,.75*v,0,'dry')
                elif who=='S': x.add(hit('sn','SN_v9' if c.isupper() else 'SN_v3',.32),u,.5*v,.08,'dry',.18)
                elif who=='X': x.add(hit('sm','Xstick',.18),u,.4*v,.15,'dry',.2)
                elif who=='H': x.add(hp(hit('hh','HitC_v4|Close' if c.isupper() else 'HitC_v2',.09),2500),u,.16*v,.28,'dry')
                elif who=='O': x.add(hp(hit('hh','HitLoose|HitO_',.28),2200),u,.15*v,.28,'dry')
                elif who=='T': x.add(hit('sh','',.12),u,.12*v,-.35,'dry')
def play(x,p,t,e,ns,g,pan=0,wet=.25,rel=.09,leg=.95,sw=0.,tr=0,**k):
    """[(sixteenth, midi or midis, length[, loudness])]"""
    for q in ns:
        a,m,l=q[:3]; v=q[3] if len(q)>3 else 1; ms=m if isinstance(m,(tuple,list)) else (m,)
        for i,c in enumerate(ms): x.add(note(p,c+tr,l*e*leg,rel,**k),t+a*e+(sw*e if int(a)%2 else 0),g*v/len(ms)**.5,pan+(i-(len(ms)-1)/2)*.12,'mus',wet)
def stab(x,t,ms,g,d=.16,who=('tp','tb')):
    for i,m in enumerate(ms): x.add(note(who[0] if m>=58 else who[1],m,d,.08),t+.002*i,g,-.4+.8*i/max(1,len(ms)-1),'mus',.35)
def swell(x,t,ms,d,g,v='tv',lo='tbv'):
    for i,m in enumerate(ms): x.add(note(v if m>=58 else lo,m,d,.25,.02),t,g,-.45+.9*i/max(1,len(ms)-1),'mus',.4)
def strs(x,t,ms,d,g,att=.12,rel=.35):
    for i,m in enumerate(ms): x.add(note('vn' if m>=62 else 'va',m,d,rel,att),t,g,(-.5,.45,-.15,.3)[i%4],'mus',.45)
def crash(x,t,g=.3,d=1.8): x.add(hit('cy','crash1_mf',d),t,g,-.2,'dry',.2)
def timp(x,t,m,g=.6,d=1.1): f=bank('ti')[1][1]; y=raw(f)[:int(d*R*1.2)]; y=np.interp(np.arange(int(d*R))*2**((m-45)/12),np.arange(len(y)),y,right=0); y*=np.linspace(1,0,len(y)); x.add(y/np.abs(y).max(),t,g,.1,'dry',.25)
# ==================================================================== Tuhaf
def knock(k,p,pat,m,g): y=load(f'{A}/table{k}.ogg'); z=np.zeros(int(.28*R)); n=min(len(y),len(z)); z[:n]=y[:n]*.85; h=lp(hit(p,pat,.16),m); z[:len(h)]+=h*g; return np.array([z,z])
def bang(k,h,g): y=load(f'{A}/slam{k}.ogg'); z=np.zeros(int(.8*R)); n=min(len(y),len(z)); z[:n]=y[:n]*.8; h=h[:len(z)]; z[:len(h)]+=h*g; return np.array([z,z])
def t_table(k): return knock(k,'bo','BongoL',700,.28)
# ==================================================================== Maske
def keys(x,t,ms,d,g,wet=.35,roll=.008): [x.add(note('ep',m,d,.12),t+i*roll,g,-.35+.7*i/max(1,len(ms)-1),'mus',wet) for i,m in enumerate(ms)]
def m_tick(): x=Mix(.2); x.add(lp(hit('sm','Xstick',.14),2200),0,.7); x.add(lp(hit('cg','Conga_HitN',.12),900),0,.4); return x.done(0)
def m_table(k): return knock(k,'cg','Tumba_HitN',600,.28)
def m_club():                              # rain on the window of a club, people inside
    x=Mix(52); n=x.n; E=env(n,3,3); w=1+.25*np.sin(TAU*np.arange(n)/R/17)
    for c,p in((0,-.6),(1,.6)): x.add(lp(hp(np.random.default_rng(20+c).normal(0,1,n),350),4200,1)*w*E,0,.045,p,'dry')
    d=np.zeros(n+R)
    for i in rnd.integers(0,n,900): f=rnd.uniform(700,2600); l=int(.03*R); u=np.arange(l)/R; d[i:i+l]+=np.sin(TAU*f*u*(1+4*u))*np.exp(-u/.006)*rnd.random()**3
    x.add(lp(d[:n],3000)*E,0,.35,.1,'dry',.6); m=load(A+'/bg_murmur.ogg'); far=lp(hp(np.tile(m,2)[:n],110),750); x.add(far*E,0,.55,-.2); return x.done(.6,0,1.6)
def m_music():                             # 96 bpm, 27 bars, quiet: keys, bass, vibraphone, a sax that takes its time
    e=60/96/4; bar=16*e; x=Mix(76); t=.1; sw=.2; N=26
    C=[((60,64,67,71),33),((60,64,66,71),38),((57,60,64,67),41),((56,62,67,71),40)]; D=[((57,60,64,67),41),((59,62,65,69),43),((60,64,67,71),36),((61,64,67,70),45)]
    ch=lambda b:(D if b//4 in(3,5) else C)[b%4]
    for b in range(N):
        c,r=ch(b); n2=ch(b+1)[1]; u=t+b*bar; keys(x,u,c,1.5,.13,.45,.012); keys(x,u+(7+sw)*e,c,.5,.09,.45)
        if b%2: keys(x,u+12*e,[m+12 for m in c[-2:]],.6,.06,.5,.04)
        if 2<=b<N-1: play(x,'cb',u,e,[(0,r,2.6),(3,r,.9,.6),(4,r+7,1.6),(7,r+12 if r<41 else r+3,1,.8),(8,r,2),(11,r+10,.9,.7),(12,r+7,1.6),(14,n2+(1 if b%2 else -1),1.7,.9)],.46,0,.08,.1,.95,sw)
        if 4<=b<N-1: drums(x,u,e,1,{'K':'k.....k...k.....','X':'....X.......X...','H':'h.H.h.H.h.H.h.H.','T':'..t...t...t...t.'},.5 if b not in(12,13) else .25,sw)
        if 12<=b<16 or 20<=b<24: strs(x,u,[m+12 for m in c[1:3]],bar*.92,.035,.7,.6)
        if 8<=b<N-1: [x.add(wah(c[1:],.13),u+a*e+(sw*e if a%2 else 0),.055,.5,'mus',.35) for a in(2,7,10,15)]
        if 12<=b<N-1: x.add(organ(c,bar*.45,.3,1.1),u,.045,-.4,'mus',.4)
    V=[[(2,76,1),(3,79,1),(4,83,3),(8,81,1),(10,79,1),(11,76,3)],[(0,78,2),(3,81,1),(6,76,1),(7,74,4)],[(2,72,1),(3,76,1),(4,79,3),(8,76,1),(10,72,1),(11,69,3)],[(0,71,2),(3,74,1),(4,80,2),(7,79,1),(8,76,5)]]
    S=[[(0,69,3),(4,72,1.6),(6,76,4),(12,74,1),(13,72,2)],[(0,71,3),(4,74,1.6),(6,77,3),(10,76,1),(11,74,1),(12,71,3)],[(0,72,2),(3,71,1),(4,67,4),(10,64,1),(11,67,1),(12,71,3)],[(0,73,2),(3,76,1),(4,79,3),(8,76,1.6),(10,73,1),(11,70,3)]]
    for k in range(4): play(x,'vb',t+(4+k)*bar,e,V[k],.17,-.3,.5,.5,1.2,sw); play(x,'sx',t+(12+k)*bar,e,S[k],.15,.12,.7,.14,.97,sw,att=.02); play(x,'vb',t+(16+k)*bar,e,V[k],.15,-.3,.5,.5,1.2,sw)
    for k in range(4): play(x,'sx',t+(20+k)*bar,e,S[k],.14,.12,.7,.14,.97,sw,att=.02); play(x,'vb',t+(20+k)*bar,e,[(9,S[k][1][1]+7,1),(11,S[k][2][1]+3,2)],.08,-.35,.6,.5,1.2,sw)
    T=t+N*bar; keys(x,T,(57,60,64,67,71),4.,.15,.5,.05); x.add(note('cb',33,2.6,.8),T,.42); x.add(note('vb',83,2.,1.),T+.55,.09,-.3,'mus',.6); y=x.done(.85,.1,1.8); return y[:,:int((T+4.9)*R)]
# ==================================================================== more colours for both
def norm(y): return y/max(1e-6,np.abs(y).max())
def wah(ms,d,mute=.6):
    """funk guitar through a wah pedal: opens and closes on every stroke"""
    return norm(moving(chic(ms,d,mute),reso(lambda s:500+1900*np.exp(-((s-.07)/.07)**2),3.5)))
def egtr(ms,d,rel=.12):
    """overdriven guitar through a cabinet"""
    n=int((d+rel)*R); y=np.zeros(n)
    for m in ms: s=string(m,d+rel,5200,.16,2.6); y+=s[:n]/np.abs(s).max()
    y=np.tanh(5*y/len(ms)**.5); y=hp(lp(y,3300,4),110); y[-int(rel*R):]*=np.linspace(1,0,int(rel*R)); return norm(bell(y,1500,.7,4))
def organ(ms,d,rel=.06,fast=6.6):
    """a drawbar organ with a turning speaker"""
    n=int((d+rel)*R); t=np.arange(n)/R; y=np.zeros(n); rot=np.sin(TAU*fast*t)
    for m in ms:
        f=hz(m); ph=TAU*f*t+.9*(f/440)*.35*rot
        for h,a in((.5,.8),(1.5,.55),(1,1),(2,.55),(3,.3),(4,.22),(6,.1)): y+=a*np.sin(h*ph+h)
    y=np.tanh(.55*y/len(ms)**.6)*(1+.22*rot)*env(n,.006,rel); return norm(lp(y,4200))
def choir(ms,d,v='a',g=1.):
    y=np.zeros(int((d+.12)*R))
    for i,m in enumerate(ms): z=talk([(m,0,d,v)],voices=(0,),wide=.10,at=.12); y[:len(z)]+=z[:len(y)]; z=talk([(m+.06*(-1)**i,.018,d-.02,v)],voices=(0,),wide=.05,at=.12); y[:len(z)]+=z[:len(y)]
    return norm(y)*g
def whoosh(d,a,b,q=1.6,peak=.6):
    n=int(d*R); t=np.arange(n)/R/d; y=moving(rnd.normal(0,1,n),reso(lambda s:a*(b/a)**np.clip(s/d,0,1),q)); return norm(hp(y,250)*np.where(t<peak,(t/peak)**2,((1-t)/(1-peak))**1.5))
def orch(x,t,r,g=1.,d=.3,minor=True):
    """the whole orchestra on one chord"""
    th=3 if minor else 4; stab(x,t,(r+12,r+19,r+24,r+24+th,r+31),.25*g,d); strs(x,t,(r+36,r+36+th),d,.13*g,.008,.12); x.add(note('cb',r,d+.2,.1),t,.6*g); x.add(note('tu',r,d),t,.4*g); timp(x,t,r,.55*g,.6); x.add(akick(),t,.7*g,0,'dry')
def punch(k=0): t=sec(.13); y=.9*np.sin(TAU*(95*t+2.2*(1-np.exp(-t/.016))))*np.exp(-t/.035)+.8*lp(hp(rnd.normal(0,1,len(t)),350),2400)*np.exp(-t/.013); return norm(np.tanh(2*y))
def barrage(x,t,n,step,g=.5,voice=True,m=50):
    """a rain of fists, and somebody who means it"""
    for i in range(n):
        u=t+i*step; v=g*(.7+.3*i/n); x.add(punch(),u,v,(-1)**i*.35,'dry',.15); x.add(hit('to','TomL' if i%2 else 'TomH',.12),u,v*.3,(-1)**i*.3,'dry')
        if voice and i%2==0: x.add(norm(talk([(m+(i//2)*.5+3,0,step*.8,'o'),(m+(i//2)*.5,step*.85,step*.95,'a')],voices=(0,),wide=.04,at=.02)),u,v*.55,0,'mus',.2)
def loom(x,t,n,step=.19,g=.5,m=33,grow=True):
    """the air itself growls: go, go, go, go"""
    for i in range(n):
        d=step*.8; s=np.arange(int(d*R))/R; v=g*((.45+.55*i/max(1,n-1)) if grow else 1); y=sum(saw(hz(m+c+1.2*np.exp(-s/.03)),c%1) for c in(-.12,.1,7.02,12.05))
        y=moving(y,reso(lambda q:230+620*np.exp(-((q-.05)/.045)**2),2.4))*(1+.5*np.sin(TAU*31*s))*env(len(s),.012,.05); x.add(norm(y),t+i*step,v,(-1)**i*.25,'mus',.35); x.add(lp(hit('bd','v5',.2),600),t+i*step,v*.7,0,'dry')
def clocktick(f=1.): t=sec(.07); return norm(np.sin(TAU*1150*f*t)*np.exp(-t/.006)+.8*np.sin(TAU*420*f*t)*np.exp(-t/.013)+.3*lp(rnd.normal(0,1,len(t)),3000)*np.exp(-t/.002))
def slash(d=.17,f=3400): return whoosh(d,f,700,2.2,.22)
def card(): t=sec(.06); return norm(lp(hp(rnd.normal(0,1,len(t)),700),2900)*(np.exp(-t/.006)+.7*np.exp(-((t-.022)/.004)**2)))
def chain():
    y=np.zeros(int(.42*R))
    for i in range(7):
        u=int((.012+i*.043+rnd.random()*.016)*R); t=sec(.09); f=rnd.uniform(700,1300); y[u:u+len(t)]+=(sum(np.sin(TAU*f*k*t+k)*np.exp(-t/(.02/k**.5)) for k in(1,1.83,2.71))*(.5+.5*rnd.random()))[:len(y)-u]
    return norm(lp(y,2600))
def heart(x,t,g=.7): x.add(lp(hit('bd','v5',.25),260),t,g,0,'dry'); x.add(lp(hit('bd','v5',.25),220),t+.17,g*.75,0,'dry'); x.add(note('cb',33,.1),t,g*.35); x.add(note('cb',31,.1),t+.17,g*.25)
def slap(x,t,e,ns,g,sw=0.):
    for a,m,l in ns: u=t+a*e+(sw*e if int(a)%2 else 0); x.add(bass(m,l*e*.9,m>=43),u,g*(.8 if m>=43 else 1)); x.add(note('cb',m,l*e*.8,.05),u,g*.25)
# ==================================================================== Tuhaf
def t_gamewin():                           # the pose: fists, choir, brass and a guitar that knows no shame
    e=.119; x=Mix(5.85); t=.45; barrage(x,.03,7,.06,.5); orch(x,t,41,1.1,.25); crash(x,t,.3)
    drums(x,t,e,2,{'K':'K..K..K.K..K..K.','S':'....S..s....S.ss','H':'H.HhH.HhH.HhH.Hh'})
    slap(x,t,e,[(0,29,1.5),(2,41,1),(3,29,1),(5,39,1),(6,41,1.5),(8,29,1.5),(10,44,1),(11,41,1),(13,39,1),(14,36,1),(15,39,1)],.75); slap(x,t+16*e,e,[(0,37,1.5),(2,49,1),(3,37,1),(5,44,1),(6,49,1.5),(8,36,1.5),(10,48,1),(11,36,1),(13,43,1),(14,46,1),(15,40,1)],.75)
    for a,r,l in((0,41,2.6),(3,41,2.6),(6,44,1.7),(8,41,5.5),(16,37,2.6),(19,37,2.6),(22,41,1.7),(24,36,5.5)): x.add(egtr((r,r+7,r+12),l*e),t+a*e,.22,.45,'mus',.25)
    M=[(0,72,2.7),(3,68,.9),(4,72,1.7),(6,77,3.6),(10,75,.9),(11,77,.9),(12,80,2.6),(15,79,.9),(16,80,2.7),(19,77,.9),(20,73,1.7),(22,77,1.8),(24,76,2.6),(27,79,.9),(28,82,3.6)]
    play(x,'tv',t,e,M,.42,-.1,.35,.06,.94); play(x,'tv',t,e,[(a,d,l) for (a,_,l),d in zip(M,(68,65,68,72,72,72,77,75,77,73,68,73,72,76,79))],.26,.25,.35,.06,.94)
    for i in range(32): x.add(note('vs',((77,80),(77,84),(77,80),(76,79))[i//8][i%2],.08,.04),t+i*e,.13 if i%4 else .2,-.45,'mus',.3)
    T=t+32*e
    for q,r in((0,37),(3,39)): orch(x,T+q*e,r,1.05,.2,False); x.add(egtr((r,r+7,r+12),.25),T+q*e,.25,.4)
    U=T+6*e; crash(x,U,.42,1.9); orch(x,U,41,1.25,.9); x.add(egtr((41,48,53),1.2),U,.26,.4,'mus',.3); x.add(choir((65,72,77,80),1.05),U,.5,0,'mus',.5); loom(x,U+.62,3,.2,.35,29,False); return x.done(.75,.12,1.3)
def t_gamewin2():                          # one piano, golden light, then the beat falls in
    e=.15; x=Mix(5.85); t=.03
    P=[62,69,74,77,76,74,69,65, 60,67,72,76,74,72,67,64]
    for i,m in enumerate(P): x.add(note('pn',m,e*1.5,.25),t+i*e*.82,.42 if i%4==0 else .3,-.2+.03*(i%8),'mus',.45); (i%8==0 and x.add(note('pn',(38,36)[i//8],1.,.3),t+i*e*.82,.4,-.2,'mus',.35))
    x.add(whoosh(.5,500,2600,1.3,.9),t+16*e*.82-.48,.2,0,'mus',.3); T=t+16*e*.82; crash(x,T,.34); orch(x,T,38,1.,.2); drums(x,T,e,1,{'K':'K..k..K..K......','S':'....S..s....S..S','H':'hHhHhHhHhHhHhHhH'},1.1)
    slap(x,T,e,[(0,38,2),(3,38,1),(5,50,.8),(6,48,1),(7,45,1),(8,34,2),(11,34,1),(12,36,1.5),(14,48,.8),(15,49,.8)],.8)
    play(x,'pn',T,e,[(0,(74,86),1.8),(2,(69,81),.9),(3,(77,89),2.7),(6,(76,88),.9),(7,(74,86),.9),(8,(77,89),1.8),(10,(74,86),.9),(11,(70,82),.9),(12,(72,84),1.8),(14,(76,88),1.8)],.5,-.1,.35,.15,1.); play(x,'tv',T,e,[(3,69,2.7),(8,70,2.6),(12,72,3.6)],.2,.3,.4,.08)
    for a in(2,5,7,10,13,15): x.add(wah((65,69,74) if a<8 else (65,70,74),.12),T+a*e,.17,.5,'mus',.2)
    U=T+16*e; crash(x,U,.4,1.7); orch(x,U,38,1.2,.7); x.add(choir((62,69,74,77),.95),U,.45,0,'mus',.5); play(x,'pn',U,1,[(0,(62,69,74,77,86),1.1)],.6,-.1,.5,.4,1.); x.add(egtr((38,45,50),.9),U,.2,.4); return x.done(.75,.15,1.4)
def t_handwin():                           # fists, one last fist, and the pose
    x=Mix(3.2); t=.03; barrage(x,t,16,.062,.55); x.add(whoosh(.24,500,2200,1.5,.9),t+.95,.3); T=t+1.22; x.add(punch(),T,1.,0,'dry',.4); crash(x,T,.38,1.7); orch(x,T,41,1.2,.16); e=.119
    play(x,'tv',T,e,[(2,72,.9),(3,77,.9),(4,80,1.8),(6,79,.9),(7,82,.9),(8,84,4.5)],.42,-.1,.35,.08); play(x,'tv',T,e,[(2,68,.9),(3,72,.9),(4,77,1.8),(6,75,.9),(7,79,.9),(8,81,4.5)],.27,.25,.35,.08); slap(x,T,e,[(2,41,.9),(3,41,.9),(4,46,1.8),(6,48,.9),(7,36,.9),(8,41,4)],.7)
    U=T+8*e; orch(x,U,41,1.05,.5,False); x.add(egtr((41,48,53),.65),U,.22,.4); return x.done(.7,.1,1.1)
def t_handlose():                          # the picture freezes, an arrow comes in from the left: to be continued
    x=Mix(3.9); t=.03; e=.135
    for i,m in enumerate((43,58,62,67,70,67,62,69,41,57,62,65)): y=string(m,.9,3000,.24,1.3); x.add(norm(y),t+i*e,.42 if i%8 else .55,-.15+.04*(i%5),'mus',.35)
    T=t+12*e+.04; orch(x,T,43,1.05,.12); x.add(punch(),T,.9,0,'dry',.3); y=np.zeros((2,x.n)); drums(x,T,e,1,{'K':'K..K....K..','S':'....S.....S'},1.); slap(x,T,e,[(0,31,1.6),(2,43,.8),(3,46,.8),(4,41,1.4),(6,43,.8),(7,38,.8),(8,39,1.6),(10,38,.8)],.95)
    for a in(2,5,7): x.add(wah((62,67,70),.12),T+a*e,.22,.45)
    return stop(x.done(.7,.1),3.02,.8)
def t_gamelose():                          # time stands still
    x=Mix(5.3); t=.03
    for i in range(4): x.add(clocktick(1. if i%2 else .88),t+i*.25,.45,(-1)**i*.2,'dry',.3)
    T=t+1.; x.add(norm(whoosh(.95,2600,130,1.8,.15)),T,.6,0,'mus',.4); x.add(punch(),T,.8,0,'dry',.4); s=sec(1.3); x.add(norm(np.sin(TAU*np.cumsum(70+170*np.exp(-s/.3))/R)*env(len(s),.01,.4)),T,.45); c=hit('cy','crash1_mf',.9)[::-1]
    for i in range(3): x.add(lp(clocktick(.6),1100),T+1.15+i*.42*(1+.12*i),.4-.08*i,0,'mus',.9)
    U=T+2.35; x.add(c*np.linspace(0,1,len(c))**2,U-.9,.25,0,'mus',.3); orch(x,U,36,1.15,.35); [x.add(note('or',m,1.35,.45,.02),U,.15,(m-60)/40,'mus',.5) for m in(48,55,60,63,66)]; x.add(choir((60,63,66,72),1.3,'o'),U,.45,0,'mus',.6); x.add(note('tbv',42,.6,.1,.02),U,.3); x.add(note('tbv',41,.75,.3,.02),U+.6,.35); return x.done(.8,0,1.6)
def t_penalty(): x=Mix(1.75); loom(x,.02,6,.2,.75,32); [x.add(note('or',m,.75,.35,.3),.55,.12,(m-50)/30,'mus',.4) for m in(44,50,51)]; return x.done(.6,0,1.1)
def t_opened():
    x=Mix(1.85); t=.02; barrage(x,t,6,.058,.5,False); U=t+.4; x.add(punch(),U,.8,0,'dry',.3); orch(x,U,41,1.05,.14); V=U+.24; orch(x,V,44,1.05,.4,False); crash(x,V,.25,1.1); x.add(egtr((44,51,56),.5),V,.2,.4); x.add(choir((68,72,75,80),.5),V,.3,0,'mus',.4); return x.done(.7,.1,1.)
def t_bonus():                             # something steps out from behind your shoulder
    x=Mix(2.); t=.02; c=hit('cy','crash1_mf',.62)[::-1]; x.add(c*np.linspace(0,1,len(c))**1.5,t,.3); x.add(whoosh(.62,350,2400,1.8,.93),t,.35,0,'mus',.3)
    for i,m in enumerate((53,56,60,63,65,68,72,75)): x.add(note('vb',m,.4,.3),t+.08+i*.062,.2+.015*i,(-1)**i*.35,'mus',.4)
    U=t+.64; x.add(choir((65,68,72,77,80),.75),U,.5,0,'mus',.5); orch(x,U,41,.95,.3); x.add(egtr((53,60),.7),U,.17,.4); return x.done(.75,0,1.2)
def t_start():                             # they walk in; the air growls
    x=Mix(2.9); t=.02; loom(x,t,5,.2,.55,29); c=hit('cy','crash1_mf',.8)[::-1]; x.add(c*np.linspace(0,1,len(c))**2,t+.25,.25); e=.119; T=t+1.06; orch(x,T,41,1.1,.12); x.add(punch(),T,.8,0,'dry',.3); slap(x,T,e,[(0,29,1),(2,41,.8),(3,44,.8),(4,46,.8),(5,47,.8),(6,48,1.6)],.8); drums(x,T,e,1,{'K':'K..k..K.','S':'....S..S','H':'hhhhhhhh'}); [x.add(wah((65,68,72),.12),T+a*e,.2,.45) for a in(2,3,5)]
    U=T+8*e; crash(x,U,.33,1.); orch(x,U,41,1.1,.4); x.add(egtr((41,48,53),.6),U,.22,.4); return x.done(.7,.1,1.1)
def t_click(k): x=Mix(.2); x.add(lp(punch(),1500),0,.6); x.add(lp(note('mb',(41,43,38)[k],.1,.07),1300),0,.35); return x.done(0)
def t_select(): x=Mix(.36); x.add(bass(41,.09),0,.6); x.add(bass(47,.2,True),.08,.75); x.add(lp(punch(),1300),.08,.3); return x.done(0)
def t_tick(): x=Mix(.2); x.add(lp(clocktick(.8),2200),0,.8); x.add(lp(hit('bo','BongoL',.12),900),0,.4); return x.done(0)
def t_warn(): x=Mix(.62); loom(x,0,2,.2,.8,33,False); return x.done(0)
def t_slam(k): x=Mix(.8); x.add(punch(),0,1.,0,'dry'); timp(x,0,41,.7,.75); return bang(k,x.b['dry'][0],.65)
def t_club():                              # a street that is not quite right: wind, voices, and now and then the air growls
    x=Mix(52); m=load(A+'/bg_murmur.ogg'); n=x.n; hall=lp(hp(np.tile(m,2)[:n],140),900); E=env(n,3,3); x.add(hall*E,0,.55,-.25,'dry',.5); w=1+.6*np.sin(TAU*np.arange(n)/R/11+1)
    for c,p in((0,-.5),(1,.5)): z=moving(np.random.default_rng(40+c).normal(0,1,n),reso(lambda s:330+190*np.sin(TAU*s/(13+4*c)),2.2)); x.add(hp(z,150)*w*E,0,.05,p,'dry',.3)
    for a,k in((8,5),(20,4),(31,6),(43,4)): loom(x,a,k,.27,.16,29,False)
    return x.done(1.,0,2.2)
def t_music():                             # 88 bpm, 24 bars, quiet: piano and slap bass, dressed far too well
    e=60/88/4; bar=16*e; x=Mix(76); t=.1; sw=.2; N=24
    C=[((62,65,69,72),38),((62,65,70,74),34),((60,64,67,70),36),((61,64,69,73),33)]; D=[((62,67,70,74),31),((60,64,67,72),36),((60,65,69,76),41),((61,64,67,69),33)]
    ch=lambda b:(D if b//4 in(3,) else C)[b%4]
    A1=[[(0,74,1.8),(2,69,.9),(3,77,2.8),(6,76,.9),(7,74,3)],[(0,74,.9),(1,77,.9),(2,82,2.7),(5,81,.9),(6,77,1.8),(10,74,3)],[(0,76,1.8),(2,72,.9),(3,79,2.8),(6,77,.9),(7,76,3)],[(0,73,.9),(2,76,.9),(3,81,3),(8,79,.9),(9,76,.9),(10,73,3)]]
    B1=[[(2,70,1),(3,74,1),(4,79,3),(8,77,1),(9,74,3)],[(2,72,1),(3,76,1),(4,79,2),(7,82,1),(8,79,4)],[(0,81,3),(4,79,1),(5,77,1),(6,76,4)],[(0,76,1.8),(2,73,1),(3,69,1),(4,67,3),(8,73,1),(10,76,3)]]
    for b in range(N):
        c,r=ch(b); u=t+b*bar
        if b<4: play(x,'pn',u,e,[(i,(r+12,c[0],c[1],c[2],c[3],c[2],c[1],c[2])[i%8],1.6,1 if i%8==0 else .7) for i in range(16)],.2,-.15,.45,.2,1.)
        else: play(x,'pn',u,e,[(0,c,2.6),(7,c,1.2,.6)],.2,-.3,.4,.15,1.,sw)
        if 4<=b<N-1:
            slap(x,u,e,[(0,r,2),(3,r,.8),(5,r+12,.7),(6,r+10,.8),(8,r,1.6),(11,r+7,.8),(12,r+12,.8),(14,ch(b+1)[1]+1,1.4)],.36,sw); drums(x,u,e,1,{'K':'K..k..K..k......','S':'....s.......s..s','H':'hHhHhHhHhHhHhHhH'},.5,sw)
            for a in(2,5,7,10,13): x.add(wah(c[1:],.12),u+a*e+(sw*e if a%2 else 0),.07,.5,'mus',.25)
        if 12<=b<16: strs(x,u,[m+12 for m in c[:2]],bar*.92,.05,.5)
        if b in(11,19): loom(x,u+8*e,4,2*e,.13,29,False)
    for k in range(4):
        play(x,'pn',t+(4+k)*bar,e,A1[k],.26,.05,.45,.2,1.,sw); play(x,'pn',t+(8+k)*bar,e,[(a,(m,m+12) if m<79 else m,l) for a,m,l in A1[k]],.28,.05,.45,.2,1.,sw); play(x,'tv',t+(12+k)*bar,e,B1[k],.11,.15,.6,.12,.95,sw); play(x,'pn',t+(16+k)*bar,e,A1[k],.26,.05,.45,.2,1.,sw)
        play(x,'tv',t+(16+k)*bar,e,[(8,ch(k)[0][2],7)],.07,.3,.6,.2)
        if k<3: play(x,'pn',t+(20+k)*bar,e,[(a,m-12,l) for a,m,l in A1[k]],.22,.05,.5,.2,1.,sw)
    T=t+N*bar; [x.add(note('pn',m,3.6,1.),T+.03*i,.17,(m-60)/30,'mus',.5) for i,m in enumerate((38,50,57,62,65,72,76))]; x.add(note('cb',38,2.5,.8),T,.35); y=x.done(.8,.12,1.6); return y[:,:int((T+4.9)*R)]
# ==================================================================== Maske
def org(x,t,ms,d,g,wet=.25): x.add(organ(ms,d),t,g,-.35,'mus',wet)
def cuts(x,t,n,step,g=.45):
    """everybody at once, too fast to see"""
    for i in range(n): u=t+i*step; x.add(slash(.15,3600-250*(i%3)),u,g,(-1)**i*.6,'mus',.25); x.add(punch(),u+.03,g*.7,(-1)**i*.3,'dry')
def groove(x,t,e,c,d,L,sw,st=None):
    """one bar of acid jazz: organ, wah guitar, bass, strings on top"""
    drums(x,t,e,1,{'K':'K..k..K...K..k..','S':'....S..s.s..S..s','H':'HhHhHhHhHhHhHhHh'},1.,sw); play(x,'cb',t,e,L,.6,0,.06,.06,.95,sw); [x.add(bass(q[1]+0,q[2]*e*.85,q[1]>=45),t+q[0]*e+(sw*e if q[0]%2 else 0),.4) for q in L]
    for a in(0,3,6,8,11,14): org(x,t+a*e+(sw*e if a%2 else 0),c if a<8 else d,.13 if a%8 else .3,.2)
    for a in(2,5,7,10,13,15): x.add(wah((c if a<8 else d)[1:],.11),t+a*e+(sw*e if a%2 else 0),.19,.5,'mus',.2)
    if st: strs(x,t,st[0],8*e*.95,.13,.03,.1); strs(x,t+8*e,st[1],8*e*.95,.13,.03,.1)
AM=((60,64,67,71),(60,64,66,71)); FE=((57,60,64,67),(56,62,67,71)); LA=[(0,33,1.6),(3,33,.8),(4,45,1),(6,43,1),(7,45,1),(8,38,1.6),(11,38,.8),(12,50,1),(14,42,1),(15,45,.9)]; LF=[(0,41,1.6),(3,41,.8),(4,53,1),(6,48,1),(7,41,1),(8,40,1.6),(11,40,.8),(12,47,1),(14,44,1),(15,40,.9)]
def m_gamewin():                           # the treasure is out of the building before anyone blinks
    e=.127; x=Mix(5.9); t=.33; sw=.1; cuts(x,.02,3,.095,.5); crash(x,t,.28); groove(x,t,e,*AM,LA,sw,((72,76),(72,78))); groove(x,t+16*e,e,*FE,LF,sw,((72,77),(74,80)))
    M=[(0,76,1.8),(2,79,.9),(3,81,2.6),(6,79,.9),(7,76,.9),(8,78,1.8),(10,74,.9),(11,76,3.4),(16,77,1.6),(18,76,.9),(19,72,2.6),(22,76,1.8),(24,80,.9),(25,79,.9),(26,83,2.6),(29,80,.9),(30,76,1.7)]
    play(x,'vs',t,e,M,.22,.2,.35,.06,.8,sw); play(x,'sx',t,e,M,.5,-.05,.35,.06,.96,sw,tr=-12,att=.008); T=t+32*e
    for q,ms,r in((0,(60,64,69,72),41),(3,(59,64,68,74),40)): stab(x,T+q*e,ms,.27,.16); x.add(note('cb',r,.3),T+q*e,.7); x.add(akick(),T+q*e,.8,0,'dry'); x.add(hit('sn','SN_v9',.3),T+q*e,.42,0,'dry',.2); org(x,T+q*e,ms,.16,.22); x.add(slash(),T+q*e-.05,.3,.5)
    U=T+6*e; crash(x,U,.38,1.8); orch(x,U,45,.8,.4); org(x,U,(57,64,67,72,76),1.,.26,.4); x.add(egtr((45,52,57),.9),U,.17,.45,'mus',.3); x.add(norm(talk([(76,0,.95,'a')],voices=(0,),wide=.05)),U,.3,0,'mus',.55); [x.add(slash(.2,3000),U+a,.22,p,'mus',.3) for a,p in((.0,-.6),(.09,.6))]; return x.done(.7,.12,1.3)
def m_gamewin2():                          # all at once: cuts, a silhouette, then the band kicks the door in
    e=.114; x=Mix(5.7); t=.03; sw=0.
    x.add(note('cb',33,.5,.1),t,.7); org(x,t,(57,60,64),.4,.2); cuts(x,t+.42,12,.068,.45); x.add(whoosh(.3,400,2600,1.5,.9),t+1.2,.3); T=t+1.5; x.add(slash(.32,3200),T-.06,.6,0,'mus',.4); crash(x,T,.42); orch(x,T,45,1.1,.2)
    groove(x,T,e,*AM,LA,sw,((76,81),(74,78))); groove(x,T+16*e,e,*FE,[(a,m,l) for a,m,l in LF[:8]]+[(14,44,1),(15,40,.9)],sw,((72,77),(74,80)))
    M=[(0,81,.9),(1,79,.9),(2,76,.9),(3,81,2.6),(6,84,1.8),(8,83,.9),(9,81,.9),(10,78,.9),(11,74,3.6),(16,77,.9),(17,79,.9),(18,81,.9),(19,84,2.6),(22,81,1.8),(24,80,1.7),(26,83,1.7),(28,86,3.4)]
    play(x,'vs',T,e,M,.26,.1,.35,.06,.85); play(x,'tv',T,e,[(a,m-12,l) for a,m,l in M],.34,-.2,.3,.06,.92); U=T+32*e
    x.add(slash(.25,3200),U-.05,.5,.3,'mus',.3); crash(x,U,.35,1.2); orch(x,U,45,1.05,.12); org(x,U,(57,64,69,72,76),.14,.25); return x.done(.65,.1,1.)
def m_handwin():
    e=.127; x=Mix(3.3); t=.02; cuts(x,t,6,.07,.5); T=t+.52; x.add(slash(.28,3200),T-.06,.5,0,'mus',.3); crash(x,T,.33,1.3); orch(x,T,45,.9,.12); groove(x,T,e,AM[0],FE[1],LA[:8]+[(12,40,1),(14,44,1),(15,40,.9)],.1,((72,76),(74,80)))
    play(x,'sx',T,e,[(1,64,.9),(2,67,.9),(3,69,2.6),(6,72,.9),(7,74,.9),(8,76,2.6),(11,79,.9),(12,80,1.8),(14,83,1.8)],.5,-.05,.35,.06,.96,.1,att=.008); U=T+16*e; stab(x,U,(57,60,64,69),.26,.14); org(x,U,(57,64,67,72,76),.16,.26); x.add(akick(),U,.8,0,'dry'); x.add(note('cb',33,.4,.2),U,.8); x.add(slash(.2,3000),U-.04,.3,.5); return x.done(.65,.12,1.)
def m_handlose():                          # a blue velvet room, a piano, and a voice behind the curtain
    x=Mix(3.9); t=.03; e=.165
    for i,m in enumerate((45,60,64,69,64,60,44,59,64,68,64,59,43,58,64,67,41,57,62,65)): x.add(note('pn',m,e*2.2,.35),t+i*e*(1 if i<16 else 1.08),.42 if m<50 else .27,-.25+.02*(m-50),'mus',.55)
    v=lambda m,a,l,g: x.add(norm(talk([(m,0,l,'a')],voices=(0,),wide=.03,at=.2)),t+a*e,g,.1,'mus',.8)
    v(76,.0,5.2*e,.24); v(75,6,5.*e,.22); v(74,12,3.6*e,.2); v(72,16.4,4.6*e,.2); play(x,'cb',t,e,[(0,33,4),(6,32,4),(12,31,3),(16.5,29,4)],.4,0,.2,.3); return x.done(.95,0,2.)
def m_gamelose():                          # the club closes, it still rains
    x=Mix(5.3); t=.03; e=.235; n=x.n; x.add(lp(hp(rnd.normal(0,1,n),400),3800,1)*env(n,.3,1.2),0,.035,0,'dry')
    for i,(c,r) in enumerate((((60,64,67,71),45),((60,64,66,69),42),((57,60,65,69),41),((56,59,62,67),40))): keys(x,t+i*4*e,c,e*3.7,.17,.5,.02); x.add(note('cb',r,e*3.2,.3),t+i*4*e,.7,0,'mus',.1); x.add(hit('sm','Xstick',.18),t+(i*4+2)*e,.16,.2,'dry',.35); x.add(wah(c[1:],.2,1.),t+(i*4+3)*e,.09,.5,'mus',.5)
    play(x,'sx',t,e,[(0,76,2.8),(3,74,.9),(4,72,2.8),(7,71,.9),(8,69,2.8),(11,67,.9),(12,68,1.8),(14,71,1.8)],.46,-.05,.55,.14,.97,att=.02)
    U=t+16*e; keys(x,U,(57,60,64,67,71),1.4,.18,.55,.05); x.add(note('cb',33,1.4,.4),U,.7); x.add(note('sx',69,1.1,.4,.03,lambda s:.15*np.sin(TAU*4.6*s)*np.minimum(1,s/.5)),U,.4,-.05,'mus',.6); return x.done(.9,0,1.8)
def m_penalty(): x=Mix(1.75); t=.02; x.add(chain(),t,.3,.2,'mus',.3); heart(x,t+.05,.8); T=t+.5; stab(x,T,(44,50,53,59),.27,.55); org(x,T,(44,50,53,59),.6,.2); x.add(note('cb',32,.7,.2),T,.8); x.add(akick(),T,.8,0,'dry'); x.add(chain(),T,.2,-.3,'mus',.3); return x.done(.7,.1,1.1)
def m_opened():
    x=Mix(1.8); t=.02; [x.add(card(),t+i*.075,.5,-.4+.4*i,'dry',.25) for i in range(3)]; U=t+.3; x.add(slash(.2,3200),U-.05,.45); e=.127; stab(x,U,(60,64,66,69),.24,.1); org(x,U,(60,64,66,69),.12,.25); x.add(note('cb',38,.2),U,.75); x.add(akick(),U,.8,0,'dry'); [x.add(wah((64,66,69),.11),U+a*e,.24,.45) for a in(1,2)]
    V=U+3*e; crash(x,V,.24,1.); org(x,V,(59,62,67,71,76),.6,.26,.35); stab(x,V,(59,62,67,71),.22,.3); x.add(note('cb',43,.6,.2),V,.8); x.add(akick(),V,.7,0,'dry'); return x.done(.7,.1,1.)
def m_bonus():                             # "I am thou": a heartbeat, a flame, the mask is off
    x=Mix(2.1); t=.02; heart(x,t,.9); heart(x,t+.4,1.); x.add(whoosh(.5,300,2400,1.6,.92),t+.36,.45,0,'mus',.3); x.add(chain(),t+.62,.2,.3,'mus',.3); U=t+.86; crash(x,U,.36,1.2); orch(x,U,45,1.,.3); org(x,U,(57,64,69,72,76),.75,.26,.4); x.add(egtr((45,52,57),.75),U,.24,.4,'mus',.3); x.add(norm(talk([(81,0,.75,'a')],voices=(0,),wide=.05)),U,.22,0,'mus',.6); return x.done(.7,0,1.2)
def m_start():                             # fingers snap, the bass walks in, a card is thrown
    x=Mix(2.9); q=.262; t=.03; r=load(f'{CL}/Clap_rr2.wav'); i=int(np.argmax(np.abs(r)>.1)); s=bell(hp(r[i:i+int(.09*R)],900),1700,.5,6); s=norm(s)*np.linspace(1,0,len(s))
    for a in(1,3,5): x.add(s,t+a*q,.22,.2,'dry',.5)
    play(x,'cb',t,q,[(0,33,.9),(1,36,.9),(2,38,.9),(2.667,39,.3),(3,40,.9),(4,43,.6),(4.667,44,.3),(5,45,.9)],.85,0,.1); [x.add(wah((60,64,67),.12),t+a*q,.2,.45,'mus',.25) for a in(3.5,4.5,5.5)]; [x.add(card(),t+(5.5+k*.22)*q,.35,-.4+.4*k,'dry',.2) for k in range(2)]
    U=t+6*q; x.add(slash(.25,3300),U-.06,.5,0,'mus',.3); crash(x,U,.3,1.1); orch(x,U,45,.95,.14); org(x,U,(57,60,64,67,71),.85,.24,.4); return x.done(.65,.1,1.1)
def m_click(k): x=Mix(.2); x.add(lp(card(),2000+200*k),0,.6); x.add(lp(punch(),900),.004,.45); return x.done(0)
def m_select(): x=Mix(.36); x.add(card(),0,.45); x.add(note('cb',45,.08),0,.6); x.add(note('cb',52,.16),.075,.8); x.add(organ((64,),.1),.075,.12); return x.done(0)
def m_warn(): x=Mix(.62); [(x.add(organ((45,51),.1 if a==0 else .24),a,.45),x.add(note('cb',(39,38)[a>0],.2),a,.7)) for a in(0,.17)]; return x.done(0)
def m_slam(k): x=Mix(.8); x.add(slash(.16,2800),0,.5,0,'dry'); x.add(akick(),.03,.9,0,'dry'); return bang(k,x.b['dry'][0],.6)
for k in[k for k in globals() if k.startswith(P+'_')]: globals()[k[2:]]=globals()[k]
exec('LEVEL='+TAIL.replace("/r_{name}","/"+P+"_{name}"))