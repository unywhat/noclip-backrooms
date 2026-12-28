import json,os,sys
P=os.environ.get('PRISM') or os.path.expanduser('~')+'/.var/app/org.prismlauncher.PrismLauncher/data/PrismLauncher'; G=sys.argv[1]; L=G+'/libraries'
def path(n):
    ext='jar'
    if '@' in n: n,ext=n.split('@')
    p=n.split(':'); c='-'+p[3] if len(p)>3 else ''
    return '%s/%s/%s/%s/%s-%s%s.%s'%(L,p[0].replace('.','/'),p[1],p[2],p[1],p[2],c,ext)
def ok(l):
    r=l.get('rules')
    if not r: return True
    a=False
    for x in r:
        o=x.get('os',{}).get('name')
        if o is None or o in('linux','linux-x86_64'): a=x['action']=='allow'
    return a
cp=[];seen={}
mc=json.load(open(P+'/meta/net.minecraft/1.21.1.json')); nf=json.load(open(P+'/meta/net.neoforged/21.1.268.json')); lw=json.load(open(P+'/meta/org.lwjgl3/3.3.3.json'))
for m in (nf,mc,lw):
    for l in m['libraries']:
        if not ok(l): continue
        p=l['name'].split(':'); k=(p[0],p[1],p[3] if len(p)>3 else '')
        if k in seen: continue
        seen[k]=1; f=path(l['name'])
        if os.path.exists(f): cp.append(f)
        else: print('missing',f,file=sys.stderr)
mj=path(mc['mainJar']['name']); cp.append(mj)
args=(nf['minecraftArguments'])
for a,b in {'auth_player_name':__import__('os').environ.get('PNAME','Tester'),'version_name':'1.21.1','game_directory':G+'/game','assets_root':P+'/assets','assets_index_name':mc['assetIndex']['id'],'auth_uuid':__import__('os').environ.get('PID2','00000000000000000000000000000001'),'auth_access_token':'0','user_type':'legacy','version_type':'release'}.items(): args=args.replace('${%s}'%a,b)
cmd=[P+'/java/java-runtime-delta/bin/java','-Xmx3G','-Dforgewrapper.librariesDir='+L,'-Dforgewrapper.installer='+path('net.neoforged:neoforge:21.1.268:installer'),'-Dforgewrapper.minecraft='+mj]+nf.get('+jvmArgs',[])+['-cp',':'.join(cp),nf['mainClass']]+args.split()+['--width','1280','--height','720']
os.chdir(G+'/game'); open(G+'/pid','w').write(str(os.getpid())); os.execv(cmd[0],cmd)
