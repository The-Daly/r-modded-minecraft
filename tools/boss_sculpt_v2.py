"""V2: concept-matched, articulated boss sculpts. Geometry is generated in model units.
Run: python tools/boss_sculpt_v2.py --source art-review/legends-sculpt/base-textures --out /tmp/boss-v2
Requires Pillow and numpy. Original entity IDs, hitboxes, and animation pivots stay intact.
"""
import boss_sculpt as v1
import math, pathlib, argparse
from PIL import Image
import numpy as np

DATA=v1.DATA
PALETTES=v1.PALETTES
# Reassign concept-specific face, fabric, oxide, lights, and material contrast.
EXTRA={
'hollow_guardian':['9d7545','405b2d','c7a472','1c2d1a','e8ffab','9b6647'],
'goblin_king':['b07765','4e652c','d1b17a','301f25','e9d4a2','76323c'],
'forgotten_pharaoh':['dbca9e','254d76','e9bf64','29292b','adfdec','b4a17a'],
'fallen_knight':['b9a7a0','792e34','b1a19a','1c1c22','ff9b48','34363b'],
'frost_matriarch':['d7e6e9','3d6193','e3fbff','263a51','c4ffff','7eacd0'],
'broodmother':['a56d58','63363a','d4b28c','211a21','ffb14d','503d42'],
'cinder_titan':['927363','8a3b25','c5a37d','211d20','fff09b','524649'],
'drowned_admiral':['739587','253a49','c7ae75','202e30','c2ffe4','6b5043'],
'iron_commander':['b49a80','5b5947','aaa68c','292c28','e7d8b6','46463c']}
for n,p in EXTRA.items(): PALETTES[n]=PALETTES[n]+p
PALETTES['fallen_knight'][3]='f99a46'
PALETTES['goblin_king'][0]='75383e'
PALETTES['hollow_guardian'][3]='8cdb3c'
PALETTES['broodmother'][3]='f47b36'
A=v1.add
def remove(n,*prefix):
 DATA[n][:]=[r for r in DATA[n] if not any(r[1].startswith(k) for k in prefix)]
# A plate with a raised center and two chamfered shoulders. Each surface is real geometry.
def plate(n,p,k,x,y,z,w,h,d,m=0,rz=0):
 A(n,p,k,x,y,z,w*.76,h,d,m,rz=rz)
 for s in (-1,1):
  A(n,p,k+'edge'+str(s),x+s*w*.36,y,z+.20,w*.28,h*.91,d*.84,m,ry=-s*26,rz=rz)
def front(n,p,k,x,y,z,w,h,d,m=0,rz=0): A(n,p,k,x,y,z,w,h,d,m,rz=rz)
def pair(n,p,k,x,y,z,w,h,d,m,rz=0):
 for s in (-1,1): A(n,p,k+str(s),s*x,y,z,w,h,d,m,rz=s*rz)
def limbs(n,kind,fn):
 for p,s in (('right_'+kind,-1),('left_'+kind,1)): fn(p,s)
# Physical brow, nose, cheek, lips and jaw; geometry sits on face rather than covering it.
def face(n,skin=6,eye=10,brow=9,nose=None,beard=None):
 pair(n,'head','socket',1.65,-4.65,-3.56,2.4,1.45,.85,9)
 pair(n,'head','eye_v2',1.65,-4.65,-4.04,1.62,.78,.40,eye)
 if n in ('goblin_king','iron_commander','drowned_admiral'):
  pair(n,'head','pupil',1.55,-4.66,-4.29,.58,.78,.38,9)
 pair(n,'head','brow_v2',1.75,-5.53,-4.04,2.55,.72,.85,brow,-10)
 pair(n,'head','cheek_v2',2.50,-2.93,-3.40,1.75,1.6,1.45,skin,18)
 A(n,'head','nose_v2',0,-3.55,-4.22,1.2,1.9,1.65,nose if nose is not None else skin,rx=-13)
 A(n,'head','jaw_v2',0,-1.15,-3.0,5.1,1.85,2.1,skin)
 A(n,'head','lip_v2',0,-1.88,-4.14,2.7,.48,.45,beard if beard is not None else 9)
def head_shell(n,m):
 # Core is narrowed by generator; the rear/temple facets round the silhouette.
 A(n,'head','skull_rear',0,-4,.95,6.7,7.0,5.3,m)
 for s in (-1,1):
  A(n,'head','temple_facet'+str(s),s*2.8,-3.8,-.7,1.75,5.7,4.7,m,ry=s*23)
def boot(n,p,s,m=5):
 A(n,p,'ankle_wrap',0,8.9,0,4.5,2.3,4.6,m)
 A(n,p,'toe',0,10.65,-1.0,4.6,2.55,5.8,m)
 A(n,p,'sole',0,11.75,-.95,4.75,.65,6.0,9)
# Ancient forest titan
n='hollow_guardian'
remove(n,'bark_pauldron','bark_forearm','root_boot','brow','jaw_root')
head_shell(n,0)
pair(n,'head','eye_hollow',1.75,-4.55,-3.77,2.0,1.15,.65,3)
pair(n,'head','bark_brow',1.9,-5.47,-4.04,3.0,1.45,1.3,0,-17)
pair(n,'head','root_jaw',2.65,-1.8,-3.4,2,3.4,1.8,6,24)
A(n,'head','mask_spine',0,-3.3,-4.05,1.5,3.9,1.3,6)
for j in range(4): A(n,'body','bark_splinter'+str(j),(-1)**j*(2.9+j%2*.6),2+j*2.0,-2.95,2.0,3.0,1.55,6 if j%2 else 0,rz=(-1)**j*22)
for p,s in [('right_arm',-1),('left_arm',1)]:
 A(n,p,'shoulder_root',s*.5,.7,0,6.9 if s<0 else 5.8,4.1,6.0,0,rz=s*15)
 for j in range(3): A(n,p,'bark_scale'+str(j),s*.5,2+j*2.25,-1.9,4.9-j*.25,2.6,2.7,6 if j%2 else 0,rz=s*(12-j*5))
 A(n,p,'moss_shelf',s*1.1,-1.25,.1,5.1,1.3,5.3,7,rz=s*14)
 for j in range(3): A(n,p,'leaf_cluster'+str(j),s*(1.8+j*.45),-2.3-j*.65,.2+j*.9,1.8,1.0,2.0,1,rz=s*(20+j*9))
 A(n,p,'wood_knuckles',0,9.4,-1.3,4.9,2.1,3.2,6)
limbs(n,'leg',lambda p,s:(A(n,p,'root_shin',0,7.2,-1,4.5,6.7,3.2,0,rz=s*9),boot(n,p,s,0),A(n,p,'root_prong',s*1.95,10.1,.1,1.2,3.7,3.2,6,rz=s*22)))
# Goblin monarch
n='goblin_king';remove(n,'nose','jaw','tusk','royal_shoulder','bracer','patched_boot')
head_shell(n,4);face(n,4,8,7,6)
pair(n,'head','tusk_v2',2.15,-1.75,-4.42,.68,1.65,.7,10,-12)
pair(n,'head','ear_inner',5.47,-3.55,-.98,1.6,3.5,.75,6,62)
for j,x in enumerate((-3.3,-1.6,0,1.6,3.3)):
 A(n,'head','crown_crest'+str(j),x,-8.8-(1-abs(x)/3.3)*.9,-3.75,1.15,2.1+(1-abs(x)/3.3)*1.1,1.15,1,rz=x*5)
 A(n,'head','crown_gem'+str(j),x,-7.65,-4.7,.75,.75,.55,3 if j%2 else 7,rz=45)
plate(n,'body','royal_corsem',0,5.3,-2.85,7.4,5.1,1.55,0)
for j in range(4):
 A(n,'body','tunic_lapel'+str(j),(-1)**j*(2.4+j*.12),2.8+j*1.5,-3.6,1.4,2.25,.78,1,rz=(-1)**j*24)
for p,s in [('right_arm',-1),('left_arm',1)]:
 for j in range(3): A(n,p,'leather_lame'+str(j),s*.2,j*1.32-.3,0,6.0-j*.44,1.75,5.75-j*.20,0,rz=s*11)
 A(n,p,'shoulder_trim',0,.4,-2.9,5.5,.65,.75,1,rz=s*12)
 A(n,p,'bracer_v2',0,7.1,-1.55,4.5,4.0,2.2,5)
 for j in range(2): A(n,p,'bracer_fastener'+str(j),0,6.3+j*1.8,-2.77,4.2,.7,.55,1)
limbs(n,'leg',lambda p,s:(A(n,p,'coat_flap',s*.15,1.6,-2.2,3.7,4.1,1.2,11,rz=s*8),boot(n,p,s)))
# Pharaoh
n='forgotten_pharaoh';remove(n,'chin_mask','mask_cheek','nemes','collar','inlay','kilt')
head_shell(n,4);face(n,6,10,7)
for s in (-1,1):
 for j in range(5): A(n,'head','nemes_fold'+str(s)+str(j),s*(3.2+j*.16),-6.4+j*1.28,.38,2.1+j*.20,1.55,5.8,7 if j%2 else 1,rz=s*(10+j*2))
 A(n,'head','nemes_edge'+str(s),s*4.15,-2.4,-2.9,.7,7.2,1.0,8,rz=s*12)
for j in range(3):
 A(n,'body','collar_tier'+str(j),0,1.0+j*.90,-2.7-j*.15,8.8-j*1.2,1.5,1.35,1 if j%2==0 else 7)
for p,s in [('right_arm',-1),('left_arm',1)]:
 for j in range(4): A(n,p,'linen_binding'+str(j),0,3+j*1.56,-.05,4.3,1.05,4.3,6 if j%2 else 11,rz=s*7)
 A(n,p,'gold_gauntlet',0,8.7,-1.65,4.3,2.8,1.55,1)
for p,s in [('right_leg',-1),('left_leg',1)]:
 for j in range(3): A(n,p,'kilt_strip'+str(j),(j-1)*1.16,2.25+j*.27,-2.1,1.20,5.0+j*.35,1.1,7 if j%2 else 8,rz=(j-1)*6)
 A(n,p,'shin_linen',0,7.0,-1.55,4.1,3.6,1.8,6);boot(n,p,s,1)
# Fallen knight
n='fallen_knight';remove(n,'helmet_cap','visor_brow','breath_guard','cheek_plate','plume','breastplate','keel','pauldron','vambrace','greaves','torn_tabard')
head_shell(n,11)
A(n,'head','helmet_crown',0,-7.5,0,7.6,2.9,7.0,0)
A(n,'head','helmet_top',0,-9.0,.2,5.8,1.0,5.8,11)
A(n,'head','visor_slot',0,-4.6,-3.86,6.6,1.2,.85,9)
A(n,'head','visor_fire',0,-4.6,-4.32,5.0,.44,.34,3)
plate(n,'head','visor_upper',0,-5.78,-4.0,8.2,1.25,1.35,0)
plate(n,'head','visor_lower',0,-2.45,-4.0,7.0,3.3,1.5,11)
for j in range(4): A(n,'head','breathing_slot'+str(j),(j-1.5)*.9,-2.25,-4.82,.38,1.55,.38,9,rz=(j-1.5)*6)
for j in range(4): A(n,'head','plume_v2'+str(j),0,-9.2-j*.49,.6+j*1.1,1.8-j*.15,2.1,2.0,7,rx=-20-j*4)
plate(n,'body','chest_steel',0,3.35,-2.75,9.25,5.5,2.15,0)
for j in range(3): A(n,'body','belly_lame'+str(j),0,6.25+j*1.3,-2.7,8.0-j*.3,1.7,1.5,11 if j%2 else 0)
for p,s in [('right_arm',-1),('left_arm',1)]:
 for j in range(3): A(n,p,'steel_lame'+str(j),s*.3, -.2+j*1.4,0,6.4-j*.48+(s<0)*.5,2.0,6.0-j*.35,0 if j%2==0 else 11,rz=s*13)
 for j in range(2 if s>0 else 3): A(n,p,'shoulder_spike'+str(j),s*(1.4+j*.55),-2.5-j*.35,-1.8+j*1.7,1.45,3.4-j*.35,1.55,1,rz=s*(22+j*12))
 plate(n,p,'vambrace_v2',0,7.0,-1.6,4.9,4.8,2.1,0)
 A(n,p,'gauntlet',0,9.1,-.8,4.8,2.2,4.6,11)
for p,s in [('right_leg',-1),('left_leg',1)]:
 plate(n,p,'greave_v2',0,7.9,-1.7,4.8,5.1,1.8,0)
 A(n,p,'knee_v2',0,4.25,-2.1,4.35,2.6,1.95,1,rz=s*8);boot(n,p,s,11)
 A(n,p,'tabard_flap',s*.1,2,-2.8,3.0,4.8,1.0,7,rz=s*9)
for j in range(3): A(n,'body','cape_fold'+str(j),(j-1)*2.6,8.8+j*.3,2.9,2.75,14.0-j*.9,.95,7,rx=9+j*2,rz=(j-1)*6)
# Frost monarch
n='frost_matriarch';remove(n,'crystal_corset','mantle','ice_shard','ice_cuff','frost_boot')
head_shell(n,4);face(n,6,10,2)
for s in (-1,1):
 for j in range(3): A(n,'head','ice_diadem'+str(s)+str(j),s*(2.25+j*.6),-8.8-j*.2,-1.2+j*1.35,1.4,4.4-j*.3,1.6,8 if j%2 else 11,rz=s*(17+j*12))
plate(n,'body','ice_cuirass',0,3.6,-2.65,6.9,6.4,1.65,2)
for s in (-1,1):
 for j in range(3): A(n,'body','ice_necklace'+str(s)+str(j),s*(1.25+j*.8),2.0-j*.42,-3.68,.78,1.5,.78,8,rz=s*25)
for p,s in [('right_arm',-1),('left_arm',1)]:
 for j in range(3): A(n,p,'crystal_shoulder'+str(j),s*(.65+j*.52),-.9-j*.25,.9-j*1.1,2.0,3.9-j*.35,2.1,1 if j%2 else 11,rz=s*(24+j*12))
 A(n,p,'ice_vambrace_v2',0,7.1,-1.5,4.4,4.1,2.3,11)
 A(n,p,'ice_ridge',0,7.0,-2.8,1.1,4.1,1.0,8)
for p,s in [('right_leg',-1),('left_leg',1)]:
 for j in range(3): A(n,p,'gown_panel'+str(j),s*(j-1)*1.15,4.0+j*.3,-2.0+(j==2)*1.0,1.7,10.0-j*.5,1.65,11 if j%2 else 2,rz=s*(5+j*4))
 boot(n,p,s,2)
for j in range(3): A(n,'body','frost_mantle'+str(j),(j-1)*2.7,8.35,2.7,3,13.4-j*.6,1.3,11,rx=10,rz=(j-1)*10)
# Basalt fire titan
n='cinder_titan';remove(n,'horn','horn_tip','brow','basalt_jaw','rib_plate','basalt_shoulder','heated_seam','basalt_fist','basalt_boot')
head_shell(n,0)
pair(n,'head','ember_eye',1.7,-4.55,-3.8,2.0,1.1,.85,10)
pair(n,'head','stone_brow',1.85,-5.3,-4.08,3.1,1.4,1.55,0,-20)
plate(n,'head','basalt_mask',0,-1.65,-3.75,6.7,2.8,1.6,11)
for s in (-1,1):
 for j,(x,y,w,h,ang) in enumerate(((3.1,-7.4,3.0,3.9,35),(4.7,-9.7,2.45,3.7,18),(4.7,-12.1,1.55,3.0,-16),(3.95,-13.35,1.0,1.85,-37))):
  A(n,'head','curled_horn'+str(s)+str(j),s*x,y,.2,w,h,w,6 if j<2 else 11,rz=s*ang)
 for j in range(3): A(n,'body','basalt_rib'+str(s)+str(j),s*3.2,2.0+j*2.8,-2.6,3.4,2.5,2.15,0 if j%2 else 11,rz=s*(17-j*5))
for p,s in [('right_arm',-1),('left_arm',1)]:
 A(n,p,'magma_shoulder_core',s*.5,.35,0,6.65,5.0,6.5,7,rz=s*12)
 for j in range(3): A(n,p,'basalt_lame'+str(j),s*.4,-.15+j*1.75,-.15,6.6-j*.55,1.55,6.45-j*.4,0 if j%2 else 11,rz=s*12)
 A(n,p,'ember_bracer',0,7.5,-1.5,5.1,4.6,3.0,3)
 for j in range(2): A(n,p,'basalt_bracer'+str(j),0,6.35+j*2.65,-1.7,5.6,2.15,3.1,0,rz=s*(10-j*17))
 A(n,p,'stone_fist',0,9.9,0,5.4,2.5,5.1,11)
for p,s in [('right_leg',-1),('left_leg',1)]:
 A(n,p,'magma_shin',0,7.8,-1.5,4.8,7.3,2.4,3)
 for j in range(3): A(n,p,'basalt_greave'+str(j),0,5.6+j*2.15,-1.65,5.1,1.8,2.6,0,rz=s*(10-j*8))
 boot(n,p,s,11)
# Admiral
n='drowned_admiral';remove(n,'hat_brim','hat_crown','hat_wings','hat_trim','barnacle','coat_tail','sea_boot','epaulette')
head_shell(n,4);face(n,6,10,9)
A(n,'head','tricorn_brim',0,-7.55,.1,10.8,1.15,7.0,9)
A(n,'head','tricorn_cap',0,-8.6,.5,7.7,2.75,5.8,0)
for s in (-1,1):
 A(n,'head','tricorn_corner'+str(s),s*4.25,-8.5,-.15,3.6,2.35,5.3,0,rz=s*29)
 A(n,'head','tricorn_gold'+str(s),s*4.45,-8.9,-2.84,3.8,.62,.8,1,rz=s*29)
for j in range(4): A(n,'body','coat_button'+str(j),1.45,3.7+j*1.6,-3.02,.66,.66,.65,8)
for p,s in [('right_arm',-1),('left_arm',1)]:
 A(n,p,'epaulette_v2',s*.25,-.65,0,5.2,1.45,5.4,1,rz=s*10)
 for j in range(4): A(n,p,'epaulette_tassel'+str(j),s*2.25,.6,-1.6+j*1.05,.72,1.75,.78,8,rz=s*10)
 A(n,p,'coat_sleeve',0,5.2,0,4.45,5.8,4.4,0)
for p,s in [('right_leg',-1),('left_leg',1)]:
 A(n,p,'greatcoat_tail',s*.6,2.9,1.95,4.3,7.2,1.65,7,rz=s*11)
 A(n,p,'coat_front_tail',s*.6,1.8,-1.85,3.2,4.7,1.35,0,rz=s*8);boot(n,p,s)
for p,x,y,z in [('head',2.8,-2.3,-3.55),('body',-3.4,6.4,-2.8),('left_arm',1.8,1.8,-2.4),('right_leg',-1.4,8.4,-2.5)]:
 for j in range(3): A(n,p,'barnacle_v2'+str(j),x+(j-1)*.6,y+j*.55,z,1.10-j*.10,1.10,.95,8 if j%2 else 2,rz=j*23)
# Commander
n='iron_commander';remove(n,'helmet_base','helmet_crown','visor_rim','pouch','pack','boots','arm_pad','knee_pad')
head_shell(n,6);face(n,6,10,9,6,11)
A(n,'head','helmet_shell',0,-6.8,.35,8.5,2.9,7.6,0)
A(n,'head','helmet_upper',0,-8.1,.35,7.0,1.8,6.7,1)
A(n,'head','helmet_top',0,-9.05,.35,5.4,.65,5.5,0)
for s in (-1,1):
 A(n,'head','helmet_bevel'+str(s),s*3.3,-7.8,.35,2.35,2.0,6.95,0,rz=s*32)
 A(n,'head','mustache'+str(s),s*.78,-2.08,-4.46,1.65,.7,.43,8,rz=s*10)
A(n,'head','helmet_mount',0,-6.8,-3.72,2.1,1.7,1.1,9)
for x in (-2.2,2.2):
 A(n,'body','shoulder_strap'+str(x),x,2.2,-2.92,1.35,4.5,1.1,7,rz=x*2)
 A(n,'body','shoulder_strap_back'+str(x),x,2.4,2.65,1.35,4.6,1.0,7)
for i,x in enumerate((-2.65,0,2.65)):
 A(n,'body','ammo_pouch'+str(i),x,6.25,-3.58,2.15,3.65,2.15,11)
 A(n,'body','pouch_flap'+str(i),x,4.8,-4.0,2.3,1.0,1.62,1,rx=-12)
 A(n,'body','pouch_buckle'+str(i),x,6.1,-4.73,.62,.75,.45,8)
for j in range(3): A(n,'body','molle'+str(j),0,2.35+j*.85,-3.51,5.1,.40,.45,8)
A(n,'body','backpack_v2',0,4.65,3.8,6.65,7.5,3.7,0)
A(n,'body','backpack_lid',0,1.3,3.9,6.7,1.25,3.85,1)
for j in range(2): A(n,'body','pack_strap_v2'+str(j),(j-.5)*3.65,4.7,5.8,.8,6.8,.75,7)
for p,s in [('right_arm',-1),('left_arm',1)]:
 A(n,p,'shoulder_pad',s*.3,.2,0,4.7,2.9,4.8,0,rz=s*9)
 A(n,p,'sleeve_pocket',s*1.65,3.0,0,1.2,2.9,2.8,1)
 A(n,p,'glove',0,8.9,-.25,4.3,2.4,4.2,9)
for p,s in [('right_leg',-1),('left_leg',1)]:
 A(n,p,'kneepad_v2',0,4.1,-2.1,4.25,2.65,1.3,11)
 A(n,p,'kneepad_cap',0,4.15,-2.81,3.3,1.9,.7,8);boot(n,p,s)
# Broodmother — overlapping shell scales and segmented leg casings, keep eight native joint pivots.
n='broodmother';remove(n,'carapace','abdomen_cap','abdomen_ridge','upper_shell','joint','taper')
A(n,'head','head_crown',0,-1.5,-4.2,8.8,6.2,7.1,0)
for s in (-1,1):
 A(n,'head','mandible_ridge'+str(s),s*3.7,.55,-5.4,2.3,3.2,4.4,7,ry=s*16)
 A(n,'head','eye_cluster'+str(s),s*3.1,-.6,-8.0,1.25,1.25,.9,10)
for j in range(5):
 for s in (-1,1):
  A(n,'body1','dorsal_scale'+str(j)+str(s),s*2.4,-3.8+abs(j-2)*.30,-4.5+j*2.15,5.3,2.5,2.8,0 if j%2 else 11,rx=(j-2)*10,rz=s*24)
for side,s in [('right',-1),('left',1)]:
 for seg in ('hind','middle_hind','middle_front','front'):
  p=side+'_'+seg+'_leg'
  for j in range(3): A(n,p,'chitin_upper'+str(j),s*(2.0+j*2.1),-.25,0,2.7,2.85-j*.15,2.7-j*.14,11 if j%2 else 0,rz=s*5)
  A(n,p,'knee_joint',s*8.1,0,0,2.85,2.8,2.7,7)
  for j in range(2): A(n,p,'chitin_taper'+str(j),s*(10.3+j*2.5),.06,0,3.4,2.05-j*.55,2.0-j*.55,0)
  A(n,p,'claw_tip',s*14.8,.4,0,2.0,1.0,1.1,8,rz=s*19)

# Silhouette breaks, secondary hanging gear, and rear details from the approved sheet.
n='hollow_guardian'
for s in (-1,1):
 for j in range(3):
  A(n,'body','rear_root'+str(s)+str(j),s*(1.9+j*.55),3.5+j*2.55,2.3,2.1,5.0,1.55,6,rz=s*(21-j*8))
 for j in range(2): A(n,'head','branch_split'+str(s)+str(j),s*(5.0+j*1.0),-9.9-j*1.4,.65+j*.15,1.05,3.1,1.0,6,rz=s*(43+j*14))
for p,s in [('right_arm',-1),('left_arm',1)]:
 for j in range(3): A(n,p,'hanging_moss'+str(j),s*(2.1+j*.4),1.3+j*.9,1.0-j*.9,.8,3.0+j*.5,.8,7,rz=s*16)
 for j in range(3): A(n,p,'root_finger'+str(j),(j-1)*1.5,10.0+(j==1)*.45,-.55,1.25,2.8,2.6,6,rz=(j-1)*13)
for p,s in [('right_leg',-1),('left_leg',1)]:
 A(n,p,'bark_thigh',s*.35,2.7,-1.35,4.8,5.2,2.6,0,rz=s*12)
 A(n,p,'root_heel',s*.8,9.2,2.1,2.4,4.2,2.4,6,rz=s*15)
n='goblin_king'
for p,s in [('right_arm',-1),('left_arm',1)]:
 A(n,p,'outer_pauldron',s*1.8,-.3,0,3.7,3.05,5.8,0,rz=s*28)
 for j in range(3): A(n,p,'bronze_stud'+str(j),s*.5+(j-1)*1.4,1.65,-3.24,.69,.69,.65,1,rz=35)
 A(n,p,'big_hand',0,9.7,.2,4.65,2.7,4.4,4)
for p,s in [('right_leg',-1),('left_leg',1)]:
 A(n,p,'thigh_armor',s*.25,3.1,-1.7,4.5,4.5,2.1,0)
 A(n,p,'belt_hanger',s*1.65,1.2,-1.5,1.65,4.4,1.9,1,rz=s*10)
for x in (-2.5,2.5):
 A(n,'body','rear_coat_seam'+str(x),x,6.3,2.35,2.7,10.5,1.0,11,rz=x*3)
 A(n,'body','belt_pouch'+str(x),x,9.1,-3.35,1.5,2.4,1.7,5)
n='forgotten_pharaoh'
for s in (-1,1):
 A(n,'head','nemes_rear'+str(s),s*2.1,-4.05,2.9,3.0,7.0,1.55,7,rz=s*8)
 for j in range(4): A(n,'head','nemes_gold_rear'+str(s)+str(j),s*2.1,-6.5+j*1.7,3.8,3.0,.8,.5,8,rz=s*8)
for p,s in [('right_arm',-1),('left_arm',1)]:
 A(n,p,'gilded_shoulder',s*.55,0,0,5.5,1.4,5.0,8,rz=s*19)
 for j in range(2): A(n,p,'linen_tail'+str(j),s*(1.3+j*.45),5.4+j*.6,1.7,.9,5.1,1.1,11,rz=s*14)
n='fallen_knight'
for s in (-1,1):
 A(n,'head','helmet_side'+str(s),s*3.16,-4.25,.15,1.85,5.15,5.8,0,ry=s*19)
 A(n,'head','helmet_rim'+str(s),s*3.5,-2.3,-2.85,1.4,2.85,1.65,1,rz=s*18)
for p,s in [('right_arm',-1),('left_arm',1)]:
 A(n,p,'pauldron_outer',s*1.85,-.65,0,3.55,4.4,5.7,0,rz=s*32)
 for j in range(2): A(n,p,'raised_pauldron_rivet'+str(j),s*(1.1+j*.85),.15-j*.30,-3.2,.85,.85,.72,1,rz=45)
 A(n,p,'elbow_guard',s*.5,4.9,.7,4.8,2.3,4.7,11,rz=s*9)
n='frost_matriarch'
for s in (-1,1):
 for j in range(3): A(n,'body','back_crystal_fan'+str(s)+str(j),s*(2.4+j*.65),1.8+j*1.45,2.7+j*.1,1.5,4.7-j*.4,2.0,8 if j%2 else 11,rz=s*(35+j*6))
for p,s in [('right_leg',-1),('left_leg',1)]:
 for j in range(3):
  A(n,p,'flared_skirt'+str(j),s*(1.65+j*.45),6.7+j*.7,1.65-j*1.15,1.7,7.5-j*.6,1.8,11 if j%2 else 2,rz=-s*(16+j*7))
n='cinder_titan'
for p,s in [('right_arm',-1),('left_arm',1)]:
 for j in range(2): A(n,p,'shoulder_crag'+str(j),s*(1.2+j*1.3),-1.55+j*.4,.5-j*1.8,2.5,3.2,3.0,11,rz=s*(34+j*11))
 A(n,p,'volcanic_knuckle',0,9.3,-2.1,5.8,2.8,2.3,11)
 for j in range(3): A(n,p,'knuckle_ridge'+str(j),(j-1)*1.67,9.7,-3.0,1.45,2.1,1.35,6,rz=(j-1)*12)
for p,s in [('right_leg',-1),('left_leg',1)]:
 A(n,p,'thigh_crag',s*.5,2.5,-1.0,5.8,5.3,4.1,11,rz=s*14)
 A(n,p,'heel_crag',s*.6,10.15,1.5,5.1,3.4,3.8,0,rz=s*13)
for s in (-1,1):
 for j in range(3): A(n,'body','rear_rock'+str(s)+str(j),s*2.0,2+j*3.2,2.7,4.2,3.3,2.3,11 if j%2 else 0,rz=s*17)
n='drowned_admiral'
for p,s in [('right_arm',-1),('left_arm',1)]:
 A(n,p,'ragged_cuff',0,8.8,.05,4.7,1.2,4.7,9)
 A(n,p,'sea_hand',0,9.7,.0,4.25,2.1,4.1,4)
for s in (-1,1):
 for j in range(3): A(n,'body','decayed_coat_rear'+str(s)+str(j),s*(.9+j*.9),9.2+j*.8,2.55,1.6,8.5-j*.8,1.3,0 if j%2 else 7,rx=12,rz=s*8)
n='iron_commander'
for p,s in [('right_arm',-1),('left_arm',1)]:
 A(n,p,'shoulder_bevel',s*1.2,.3,0,2.25,2.8,4.85,1,rz=s*25)
 A(n,p,'sleeve_patch',s*2.35,2.95,-.2,.7,1.65,1.6,8)
for p,s in [('right_leg',-1),('left_leg',1)]:
 A(n,p,'cargo_pocket',s*1.75,3.1,.25,1.9,3.5,3.4,0)
 A(n,p,'cargo_flap',s*1.93,1.85,.25,1.85,.9,3.6,1)
for j in range(2):
 A(n,'body','belt_utility'+str(j),(-1)**j*3.1,9.2,-1.95,1.65,2.7,2.45,11)
 A(n,'body','belt_strap'+str(j),(-1)**j*3.1,8.15,-2.5,1.65,.7,2.0,1)
A(n,'body','bedroll',0,.55,4.55,7.4,2.5,3.0,7)
A(n,'body','bedroll_end',3.65,.55,4.55,.7,2.35,2.7,8)
n='broodmother'
for j in range(5):
 A(n,'body1','dorsal_spine'+str(j),0,-5.95,-4.5+j*2.15,2.4,2.8,2.65,7,rx=(j-2)*10)
for s in (-1,1):
 for j in range(3): A(n,'body1','side_scale'+str(s)+str(j),s*4.8,-.9,-3.4+j*3.25,2.7,3.5,3.45,11,rz=s*35)
# Geometry source shared with preview. Material swatches are in nonoverlapping 64x32 logical slots.
UV=[(64+64*(i%3),32*(i//3)) for i in range(12)]
v1.UV=UV
# Generate native head core instead of blocky head and suppress vanilla hat overlay.
# HumanoidModel still uses the six native joints and hat part.
def java():
 s=v1.generate_java().replace('generated by tools/boss_sculpt.py','generated by tools/boss_sculpt_v2.py').replace('mesh,128,128','mesh,256,256')
 s=s.replace('dress(mesh.getRoot(),id);','''// Narrow core; face planes and temple facets carry the silhouette.
        mesh.getRoot().addOrReplaceChild("head",CubeListBuilder.create().texOffs(0,0).addBox(-3.25F,-7.6F,-3.3F,6.5F,7.6F,6.6F),PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("hat",CubeListBuilder.create(),PartPose.ZERO);
        dress(mesh.getRoot(),id);''')
 return s
def atlas(n,source):
 # Keep original body and limb UVs; additional geometry gets material-specific surfaces.
 im=Image.new('RGBA',(512,512));old=Image.open(source).convert('RGBA');old=old.resize((old.width*2,old.height*2),Image.Resampling.NEAREST);im.paste(old,(0,0))
 for i,(u,v) in enumerate(UV):
  c=np.array(v1.color(PALETTES[n][i])); h,w=64,128;y,x=np.mgrid[:h,:w];rng=np.random.default_rng(sum(map(ord,n))*17+i)
  noise=rng.normal(0,2,(h,w)); grain=3*np.sin(x*.3+y*.18)
  if n in ('hollow_guardian','cinder_titan'): grain+=8*np.sin(x*.33+2*np.sin(y*.12))-10*((x+3*np.sin(y*.15)).astype(int)%19==0)
  elif n in ('iron_commander','goblin_king','drowned_admiral'): grain+=3*((y%6)<2)+3*((x%6)<2) if i in (0,5,7,11) else 4*np.sin(x*.12)
  elif n=='frost_matriarch': grain+=8*np.sin((x-y)*.16)+4*(x%17<2)
  else: grain+=5*np.sin(x*.09)+3*np.cos(y*.4)
  if i in (3,10): grain*=.18
  a=np.zeros((h,w,4),np.uint8);a[:,:,:3]=np.clip(c+(noise+grain)[:,:,None],0,255);a[:,:,3]=255; im.paste(Image.fromarray(a),(u*2,v*2))
 return im
def validate():
 for n,rows in DATA.items():
  assert len({(r[0],r[1]) for r in rows})==len(rows),n
  for p,k,c,(w,h,d),r,m in rows:
   assert min(w,h,d)>0 and 2*(int(w)+int(d))<=64 and int(h)+int(d)<=32,(n,k)
   assert 0<=m<len(UV)
  assert len(rows)<120,(n,len(rows))
if __name__=='__main__':
 parser=argparse.ArgumentParser();parser.add_argument('--source',type=pathlib.Path,required=True);parser.add_argument('--out',type=pathlib.Path,required=True);args=parser.parse_args();args.out.mkdir(parents=True,exist_ok=True);validate();(args.out/'BossSculpt.java').write_text(java())
 for n in DATA: atlas(n,args.source/(n+'.png')).save(args.out/(n+'.png'))
 print({n:len(rows) for n,rows in DATA.items()});print('Total:',sum(map(len,DATA.values())))
