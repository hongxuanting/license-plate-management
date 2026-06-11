import requests

url = 'http://localhost:8080/api/vehicle/entry/image'
file_path = 'src/main/java/org/example/service/impl/a.png'

try:
    with open(file_path, 'rb') as f:
        files = {'image': ('a.png', f, 'image/png')}
        response = requests.post(url, files=files)
        print('Status:', response.status_code)
        print('Response:', response.text)
except Exception as e:
    print('Error:', str(e))
