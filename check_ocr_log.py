import os

log_file = 'logs/app.log'
if os.path.exists(log_file):
    with open(log_file, 'r', encoding='utf-8') as f:
        lines = f.readlines()
        ocr_lines = [line for line in lines if 'OCR' in line or '识别' in line or '黄色' in line]
        for line in ocr_lines[-30:]:
            print(line, end='')
else:
    print("日志文件不存在")