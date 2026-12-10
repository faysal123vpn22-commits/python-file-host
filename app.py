import os
from pathlib import Path
from flask import Flask, request, render_template, send_from_directory, abort, redirect, url_for
from werkzeug.utils import secure_filename

UPLOAD_DIR = Path(__file__).parent / "uploads"
UPLOAD_DIR.mkdir(exist_ok=True)
MAX_SIZE = 10 * 1024 * 1024  # 10 MB
ALLOWED_EXT = {'.py'}

app = Flask(__name__)
app.config['MAX_CONTENT_LENGTH'] = MAX_SIZE


def allowed_file(filename: str) -> bool:
    return Path(filename).suffix.lower() in ALLOWED_EXT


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


if __name__ == '__main__':
    app.run(host='0.0.0.0', port=5000, debug=True)
