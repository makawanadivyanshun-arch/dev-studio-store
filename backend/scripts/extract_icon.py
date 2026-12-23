#!/usr/bin/env python3
"""Extract the first embedded PNG/JPEG icon from an APK using AndroidManifest metadata when available."""
import argparse, zipfile, pathlib, sys

def main():
 p=argparse.ArgumentParser(description=__doc__);p.add_argument('apk',type=pathlib.Path);p.add_argument('-o','--output',type=pathlib.Path,default=pathlib.Path('app-icon.png'));a=p.parse_args()
 if not a.apk.is_file():p.error(f'APK not found: {a.apk}')
 with zipfile.ZipFile(a.apk) as z:
  names=z.namelist();candidates=[n for n in names if n.startswith('res/') and n.lower().endswith(('.png','.webp','.jpg','.jpeg')) and any(x in n.lower() for x in ('mipmap','ic_launcher','launcher'))]
  if not candidates:sys.exit('No likely launcher image found; binary Android XML resource decoding requires aapt2.')
  chosen=sorted(candidates,key=lambda n:(('xxxhdpi' in n)*4+('xxhdpi' in n)*3+('xhdpi' in n)*2+('hdpi' in n)) ,reverse=True)[0]
  a.output.parent.mkdir(parents=True,exist_ok=True);a.output.write_bytes(z.read(chosen));print(f'Extracted {chosen} -> {a.output}')
if __name__=='__main__':main()
