import urllib.request

url = 'http://localhost:8081/api/vehicle/recognize/local?path=f:/JavaProjects/javabasic/javazonghe/src/main/java/org/example/service/impl/a.png'

try:
    response = urllib.request.urlopen(url)
    data = response.read().decode('utf-8')
    print('识别结果:', data)
except Exception as e:
    print('Error:', str(e))
