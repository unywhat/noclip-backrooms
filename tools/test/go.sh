T=~/.cache/noclip-test; cd $T
(zsh run.sh TH > th.txt) & (VANILLA=1 LIMIT=95 zsh run.sh ME > me.txt) & (VANILLA=1 LIMIT=130 zsh run.sh PI > pi.txt) & wait; cat th.txt me.txt pi.txt | cut -c1-230
setopt nullglob; W=480 C=3 py/bin/python sheet.py o.png run/TH/game/screenshots/*.png run/ME/game/screenshots/*.png; W=480 C=5 py/bin/python sheet.py p.png run/PI/game/screenshots/*.png
