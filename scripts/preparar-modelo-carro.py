"""Rebuild the adapted mobile car asset from the licensed source (optional art step)."""
from pathlib import Path
import json
import shutil
import struct
import subprocess

ROOT=Path(__file__).resolve().parents[1]
SOURCE=ROOT/'space3d/ArtSources/CarConcept/CarConcept.glb'
OUTPUT=ROOT/'space3d/Assets/Resources/Vehicles/PrimeConcept.glb'
TEMP=ROOT/'space3d/Builds/VehicleArt'

def main():
    data=SOURCE.read_bytes()
    length=struct.unpack_from('<I',data,12)[0]
    document=json.loads(data[20:20+length])
    for node in document['nodes']:
        if node.get('name') in ('InteriorSteeringEmblem','License Plate'):
            node.pop('mesh',None)
    document['materials'][2].pop('emissiveTexture',None)
    document['materials'][2]['emissiveFactor']=[0,0,0]
    payload=json.dumps(document,separators=(',',':')).encode()
    payload+=b' '*((-len(payload))%4)
    remainder=data[20+length:]
    clean=struct.pack('<III',0x46546c67,2,20+len(payload)+len(remainder))+struct.pack('<II',len(payload),0x4e4f534a)+payload+remainder
    TEMP.mkdir(parents=True,exist_ok=True)
    intermediate=TEMP/'PrimeConcept-clean.glb'
    optimized=TEMP/'PrimeConcept-mobile.glb'
    intermediate.write_bytes(clean)
    npm=shutil.which('npm.cmd') or shutil.which('npm')
    if not npm:raise RuntimeError('Node/npm is required only to regenerate the art asset.')
    subprocess.run([npm,'exec','--yes','--package=gltfpack@1.3.0','--','gltfpack','-i',str(intermediate),'-o',str(optimized),'-si','0.25','-se','0.005','-slb','-kn','-km','-noq'],check=True)
    shutil.copyfile(optimized,OUTPUT)
    print('Updated',OUTPUT)

if __name__=='__main__':main()
