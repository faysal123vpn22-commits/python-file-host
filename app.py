import os, re, subprocess, sys
from pathlib import Path
from flask import Flask, request, render_template, send_from_directory, abort, redirect, url_for, flash
from werkzeug.utils import secure_filename

UPLOAD_DIR = Path(__file__).parent / "uploads"
UPLOAD_DIR.mkdir(exist_ok=True)
MAX_SIZE = 10 * 1024 * 1024
ALLOWED_EXT = {'.py'}

app = Flask(__name__)
app.config['MAX_CONTENT_LENGTH'] = MAX_SIZE
app.secret_key = 'filehost-secret-key'

STDLIB = {'os','sys','json','re','math','random','datetime','time','pathlib','collections','itertools','functools','typing','io','csv','hashlib','base64','urllib','http','socket','threading','subprocess','shutil','glob','argparse','logging','unittest','dataclasses','enum','abc','copy','pickle','sqlite3','xml','html','email','string','textwrap','pprint','traceback','inspect','warnings','contextlib','decimal','fractions','statistics','bisect','heapq','queue','asyncio','concurrent','multiprocessing','signal','atexit','tempfile','fileinput','linecache','codecs','locale','gettext','calendar','zoneinfo','uuid','secrets','hmac','ssl','ftplib','smtplib','poplib','imaplib','nntplib','telnetlib','uuid','ipaddress','macaddress'}

def allowed_file(filename):
    return Path(filename).suffix.lower() in ALLOWED_EXT

def extract_imports(code):
    mods = set()
    for m in re.finditer(r'^\s*(?:import|from)\s+([a-zA-Z0-9_\.]+)', code, re.M):
        top = m.group(1).split('.')[0]
        if top and top not in STDLIB:
            mods.add(top)
    return mods

def auto_install(mods):
    installed = []
    for m in mods:
        try:
            subprocess.check_call([sys.executable, '-m', 'pip', 'install', m], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
            installed.append(m)
        except Exception:
            pass
    return installed

@app.route('/', methods=['GET'])
def index():
    files = sorted(f.name for f in UPLOAD_DIR.iterdir() if f.is_file())
    return render_template('index.html', files=files)

@app.route('/upload', methods=['POST'])
def upload():
    if 'file' not in request.files:
        return 'No file part', 400
    file = request.files['file']
    if file.filename == '':
        return 'No selected file', 400
    if not allowed_file(file.filename):
        return 'Only .py files allowed', 400
    filename = secure_filename(file.filename)
    dest = UPLOAD_DIR / filename
    file.save(dest)
    code = dest.read_text(encoding='utf-8', errors='ignore')
    mods = extract_imports(code)
    installed = auto_install(mods)
    if installed:
        flash(f'تم تثبيت المكاتب تلقائياً: {", ".join(installed)}', 'success')
    return redirect(url_for('index'))

@app.route('/files/<path:name>')
def download(name):
    safe = secure_filename(name)
    path = UPLOAD_DIR / safe
    if not path.exists():
        abort(404)
    return send_from_directory(UPLOAD_DIR, safe, as_attachment=True)

@app.route('/delete/<path:name>', methods=['POST'])
def delete(name):
    safe = secure_filename(name)
    path = UPLOAD_DIR / safe
    if path.exists():
        path.unlink()
    return redirect(url_for('index'))

@app.route('/run/<path:name>', methods=['POST'])
def run_file(name):
    safe = secure_filename(name)
    path = UPLOAD_DIR / safe
    if not path.exists():
        abort(404)
    try:
        result = subprocess.run([sys.executable, str(path)], capture_output=True, text=True, timeout=30)
        output = result.stdout + (result.stderr or '')
    except Exception as e:
        output = str(e)
    return render_template('run.html', name=safe, output=output)

if __name__ == '__main__':
    app.run(host='0.0.0.0', port=5000, debug=True)
