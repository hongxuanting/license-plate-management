import urllib.request

# 测试本地图片识别
url = "http://localhost:8081/api/vehicle/recognize/local?path=f:\\JavaProjects\\javabasic\\javazonghe\\src\\main\\java\\org\\example\\service\\impl\\a.png"
try:
    response = urllib.request.urlopen(url)
    data = response.read().decode('utf-8')
    print("识别结果:", data)
except Exception as e:
    print("测试失败:", e)