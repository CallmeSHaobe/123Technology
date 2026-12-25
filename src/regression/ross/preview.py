"""Run from the repo root with Python 3 and JDK 21+. No game assets or saves required."""
import re
import os
import subprocess
import sys
from pathlib import Path

out = Path('build/ross-preview')
out.mkdir(parents=True, exist_ok=True)
package = 'com.newmaa.othtech.common.dimensions.structure.ross123b'
source = Path('src/main/java') / package.replace('.', '/')
files = [source / (name + '.java') for name in ('RossTerrain', 'RossCity', 'TokyoDistrict', 'TokyoLift', 'TokyoLiftTower', 'RossGeoFront')]
files.extend([source / 'EvaLaunch.java', source / 'VaultWorks.java', source / 'RossOutskirts.java'])
files.extend([source / 'TokyoRail.java', source / 'TokyoFort.java'])
files.extend([source / 'TokyoCivic.java', source / 'TokyoStreet.java', source / 'TokyoImpact.java'])
files.append(Path(__file__).with_name('TokyoCheck.java'))
files.append(Path(__file__).with_name('OutskirtsCheck.java'))
files.extend([source / 'RossRim.java', source / 'NorthGate.java', source.parents[1] / 'geofront/NorthPassage.java'])
files.extend([source.parents[1] / 'geofront/NorthTransit.java', source.parents[1] / 'dogma/CentralDogmaTransit.java'])
files.extend([source / 'NervHeadquarters.java', source.parents[1] / 'dogma/CentralDogmaPassage.java'])
files.append(source.parents[1] / 'geofront/NervMachineSite.java')
files.extend([source.parents[1] / 'dogma/CommandFloor.java', Path(__file__).with_name('DogmaCheck.java')])
files.extend(Path(__file__).with_name(name) for name in ('DistrictPreview.java', 'LiftAtlas.java', 'GateCheck.java', 'VaultCheck.java'))
# Inert block tokens; no FML bootstrap, tile entities or neighbour updates.
names = sorted(set(re.findall(r'\bBlocks\.(\w+)', '\n'.join(f.read_text(encoding='utf8') for f in files))))


def stub(pkg, name, body):
    path = out / (name + '.java')
    path.write_text(f'package {pkg}; import net.minecraft.block.Block; public class {name} {{ {body} }}', encoding='utf8')
    files.append(path)


stub('net.minecraft.block', 'Block', '''public String name; public Block(String n){name=n;}
    public static Block blockRegistry=new Block(""); public java.util.Set<String> getKeys(){return java.util.Set.of();}
    public Object getObject(String key){return null;}''')
stub('net.minecraft.init', 'Blocks', ''.join(f'public static Block {n}=new Block("{n}");' for n in names))
stub('com.newmaa.othtech.common.blocks.antimonia', 'AntimoniaBlocks', 'public static Block blockAntimonias=new Block("sand"); public static final byte SAND=3;')
stub('cpw.mods.fml.common.registry', 'GameRegistry', '''
    static final java.util.Map<String,Block> chisel = java.util.Map.of(
        "factoryblock", new Block("factoryblock"), "factoryblock2", new Block("factoryblock2"),
        "laboratoryblock", new Block("laboratoryblock"), "antiBlock", new Block("antiBlock"));
    public static Block findBlock(String m,String n){
        return Boolean.getBoolean("preview.chisel") && m.equals("chisel") ? chisel.get(n) : null;
    }''')
stub('gregtech.api', 'GregTechAPI', 'public static Block sBlockCasings2;')
stub('com.newmaa.othtech.common.dimensions', 'RegisterDimensions', 'public static final int GEOFRONT_ID=12324;')
stub('com.newmaa.othtech.common.dimensions.dogma', 'RegisterCentralDogma', 'public static final int ID=12323;')
stub('com.newmaa.othtech.common.blocks.fluids', 'RossFluids', 'public static Block BlockLCL=new Block("LCL");')
files.append(Path(__file__).with_name('AtriumCheck.java'))
subprocess.run(['javac', '-encoding', 'UTF-8', '-d', out, *files], check=True)
if sys.argv[1:2] == ['--outskirts']:
    subprocess.run(['java', '-Xmx1g', '-Dpreview.base=25', '-cp', out, package + '.OutskirtsCheck', *sys.argv[2:]], check=True)
    sys.exit(0)
if sys.argv[1:] == ['--impact']:
    subprocess.run(['java', '-Xmx1g', '-Dpreview.base=39', '-cp', out, package + '.TokyoCheck', '--impact'], check=True)
    sys.exit(0)
if sys.argv[1:] == ['--tokyo']:
    subprocess.run(['java', '-Xmx1g', '-cp', out, package + '.TokyoCheck'], check=True)
    sys.exit(0)
if sys.argv[1:] == ['--dogma']:
    cp = os.pathsep.join([str(out), 'src/main/resources'])
    for enabled in ('false', 'true'):
        subprocess.run(['java', '-Xmx1536m', '-Dpreview.dogma=true', '-Dpreview.chisel=' + enabled, '-cp', cp,
                        'com.newmaa.othtech.common.dimensions.dogma.DogmaCheck'], check=True)
    sys.exit(0)
if sys.argv[1:] == ['--atrium']:
    for enabled in ('false', 'true'):
        subprocess.run(['java', '-Dpreview.chisel=' + enabled, '-cp', out, package + '.AtriumCheck'], check=True)
    sys.exit(0)
if sys.argv[1:] == ['--works']:
    subprocess.run(['java', '-Xmx1g', '-cp', out, package + '.VaultCheck'], check=True)
    sys.exit(0)
if sys.argv[1:] == ['--gate']:
    subprocess.run(['java', '-Xmx1g', '-cp', out, package + '.GateCheck'], check=True)
    sys.exit(0)
if len(sys.argv) == 1:
    subprocess.run(['java', '-Xmx1g', '-cp', out, package + '.DistrictPreview'], check=True)
subprocess.run(['java', '-Xmx1g', '-cp', out, package + '.LiftAtlas', *sys.argv[1:]], check=True)
