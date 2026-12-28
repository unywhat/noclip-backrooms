import json,re,sys,glob
q={'wings':r'wing|flutter|flap|moth|insect fl','bell':r'(hotel|desk|counter|reception|service|hand|small) ?-?bell|bell.*(ding|desk|hotel)','glass':r'(tap|knock|finger|scratch).{0,20}(glass|window)|(glass|window).{0,20}(tap|knock|squeak|scratch|rub)','rumble':r'earthquake|rumble|rock ?slide|landslide|avalanche|debris|rocks? fall','siren':r'siren|air raid|alarm horn','rewind':r'rewind|tape (deck|recorder|player)|vhs|cassette|projector','dial':r'dial ?tone|phone (beep|hang|busy|pick)|busy (tone|signal)|payphone|receiver','slime':r'squelch|slime|squish|gore|tentacle','plaster':r'plaster|drywall|crumbl|scrap.{0,12}(wall|stone|concrete)|stone (drag|scrap|slid)','cable':r'cable|whip|rope|wire','burrow':r'dig|shovel|soil|gravel','music':r'music ?box|waltz|gramophone|phonograph','breathfear':r'gasp|sigh','swarm':r'swarm|flies|buzz'}
for f in glob.glob(sys.argv[1]+'/*clips_info*.json'):
    d=json.load(open(f)); part='eval' if 'eval' in f else 'dev'
    for i,m in d.items():
        if 'zero' not in m.get('license','') and 'publicdomain' not in m.get('license',''): continue
        t=m.get('title','')+' '+' '.join(m.get('tags',[]))
        for k,r in q.items():
            if re.search(r,m.get('title',''),re.I): print(k,part,i,m['title'][:70].replace('\n',' '),'|',','.join(m.get('tags',[]))[:60])
