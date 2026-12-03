"""Use the installed Edge and CDP; no browser download or app WebView needed."""
import base64
import json
import os
from pathlib import Path
import subprocess
import tempfile
import time
import urllib.request
import websocket
from PIL import Image, ImageOps, ImageDraw
from fontTools.ttLib import TTFont

ROOT = Path(__file__).parent.resolve()
PORT = 9327
EDGE = r'C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe'
profile = tempfile.mkdtemp(prefix='calculator-design-edge-')
process = subprocess.Popen([EDGE, '--headless=new', '--disable-gpu', '--no-first-run',
    '--no-default-browser-check', '--remote-allow-origins=*', '--allow-file-access-from-files',
    '--hide-scrollbars', '--remote-debugging-port='+str(PORT), '--user-data-dir='+profile,
    'about:blank'], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL,
    creationflags=subprocess.CREATE_NO_WINDOW)

class CDP:
    def __init__(self):
        for i in range(100):
            try:
                tabs=json.load(urllib.request.urlopen(f'http://127.0.0.1:{PORT}/json',timeout=2))
                url=next(t['webSocketDebuggerUrl'] for t in tabs if t['type']=='page')
                self.ws=websocket.create_connection(url,timeout=25);self.seq=0;self.errors=[];return
            except Exception:
                time.sleep(.1)
        raise RuntimeError('Edge debugger did not start')
    def call(self,method,params=None):
        self.seq+=1; seq=self.seq
        self.ws.send(json.dumps({'id':seq,'method':method,'params':params or {}}))
        while True:
            r=json.loads(self.ws.recv())
            if r.get('method')=='Runtime.exceptionThrown':self.errors.append(r['params'])
            if r.get('id')==seq:
                if 'error' in r:raise RuntimeError(r['error'])
                return r.get('result',{})
    def js(self,expression):
        r=self.call('Runtime.evaluate',{'expression':expression,'returnByValue':True,'awaitPromise':True})
        if 'exceptionDetails' in r:raise RuntimeError(r['exceptionDetails'])
        return r.get('result',{}).get('value')
    def load(self,path,width=1600,height=1240):
        self.call('Emulation.setDeviceMetricsOverride',{'width':width,'height':height,'deviceScaleFactor':1,'mobile':False})
        self.call('Page.navigate',{'url':path.as_uri()})
        for _ in range(80):
            if self.js('document.readyState')=='complete':break
            time.sleep(.05)
        self.js('document.fonts.ready.then(()=>true)')
        time.sleep(.12)
    def shot(self,path):
        result=self.call('Page.captureScreenshot',{'format':'png','captureBeyondViewport':False})
        path.write_bytes(base64.b64decode(result['data']))

checks=[]
try:
    c=CDP();c.call('Page.enable');c.call('Runtime.enable')
    for i in range(1,4):
        p=ROOT/f'dir-{i}.html';c.load(p)
        c.shot(ROOT/f'dir-{i}-first.png')
        fonts=c.js('document.fonts.check("500 24px Be") && document.fonts.check("700 24px Be")')
        assert fonts, 'Bundled font did not load'
        assert c.js('Array.from(document.images).every(i=>i.complete&&i.naturalWidth>0)')
        targets=c.js('''Array.from(document.querySelectorAll('.screen .key,.screen .icon,.screen .toggle,.screen .rowactions button,.screen .close')).every(e=>{const r=e.getBoundingClientRect();return !r.width||r.width>=47.9&&r.height>=47.9})''')
        assert targets, 'Touch target below 48 CSS px in design preview'
        # Input, precedence, continuous entry, delete, cancel, error message.
        check=c.js('''(()=>{const s=document.querySelector('.screen');const key=k=>[...s.querySelectorAll('.key')].find(b=>b.dataset.key===k).click();key('AC');for(const k of ['2','+','3','×','4','='])key(k);const result=s.querySelector('.result').textContent;if(result!=='14')throw Error('preview precedence: '+result);key('+');key('1');key('=');if(s.querySelector('.result').textContent!=='15')throw Error('continuation');key('AC');key('8');key('9');key('⌫');if(s.querySelector('.expression').textContent!=='8')throw Error('delete');key('AC');key('1');key('÷');key('0');key('=');if(!s.querySelector('.toast').textContent.includes('chia cho 0'))throw Error('zero error');key('AC');for(const k of ['1','2','5','0','×','3','+','4','8','0','='])key(k);return true})()''')
        # Open/recall/close history; theme keeps expression/result; switches update semantics.
        c.js('''(()=>{const s=document.querySelector('.screen');s.querySelector('.historyopen').click();if(!s.classList.contains('open'))throw Error('open sheet');s.querySelector('.recall').click();if(s.classList.contains('open'))throw Error('recall dismiss');if(s.querySelector('.expression').textContent!=='1,250×3+480')throw Error('recall value');s.querySelector('.settingsopen').click();const value=s.querySelector('.expression').textContent;s.querySelector('[data-theme="light"]').click();if(!s.classList.contains('light')||s.querySelector('.expression').textContent!==value)throw Error('theme state');const toggle=s.querySelector('.toggle');const before=toggle.getAttribute('aria-checked');toggle.click();if(toggle.getAttribute('aria-checked')===before)throw Error('switch');s.querySelector('.close').click();return true})()''')
        # fresh page for screenshots / inspect reduced motion and small viewport fit.
        c.load(p,390,844)
        assert c.js('document.documentElement.scrollWidth <= innerWidth'), 'Horizontal overflow'
        c.call('Emulation.setEmulatedMedia',{'features':[{'name':'prefers-reduced-motion','value':'reduce'}]})
        assert c.js('getComputedStyle(document.querySelector(".key")).transitionDuration')=='0s'
        c.shot(ROOT/'verification'/f'dir-{i}-mobile.png')
        c.call('Emulation.setEmulatedMedia',{'features':[]})
        c.load(p)
        c.shot(ROOT/f'dir-{i}.png')
        checks.append({'direction':i,'font':fonts,'input_and_interactions':check,'touch_targets_48px':targets,'mobile_no_overflow':True,'reduced_motion':True,'js_errors':len(c.errors)})
        print('Verified direction',i,flush=True)
    # Real baseline on-device screenshot is kept separate from visual prototypes.
    tags=[]
    for name in ['Regular','Medium','SemiBold','Bold']:
        f=TTFont(ROOT/'assets'/f'BeVietnamPro-{name}.ttf')
        feature_tags=sorted(set(x.FeatureTag for x in f['GSUB'].table.FeatureList.FeatureRecord)) if 'GSUB' in f else []
        widths=[f['hmtx'].metrics[f.getBestCmap()[ord(d)]][0] for d in '0123456789']
        tags.append({'weight':name,'tnum_feature':'tnum' in feature_tags,'digit_advance_widths':widths,'equal_digit_widths':len(set(widths))==1})
    report={'checks':checks,'font_features':tags,'console_errors':c.errors,'browser':'Installed Microsoft Edge via headless CDP','scope':'Standalone design previews, not Android implementation'}
    (ROOT/'verification'/'preview-tests.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
    contact=Image.new('RGB',(1600,1240*3),'white')
    for i in range(1,4):contact.paste(Image.open(ROOT/f'dir-{i}.png').convert('RGB'),(0,(i-1)*1240))
    contact.save(ROOT/'three-directions.jpg',quality=92)
    # First and final renders side by side, without relabeling prototypes as native screenshots.
    for i in range(1,4):
        first=Image.open(ROOT/'verification'/f'dir-{i}-round-1.png').convert('RGB')
        final=Image.open(ROOT/f'dir-{i}.png').convert('RGB')
        pair=Image.new('RGB',(3200,1300),'#e7e4ec')
        pair.paste(first,(0,60));pair.paste(final,(1600,60))
        draw=ImageDraw.Draw(pair);draw.text((30,25),'FIRST RENDER',fill='#292133');draw.text((1630,25),'REFINED RENDER',fill='#292133')
        pair.save(ROOT/'verification'/f'dir-{i}-polish-comparison.jpg',quality=90)
finally:
    try:c.ws.close()
    except Exception:pass
    process.terminate()
