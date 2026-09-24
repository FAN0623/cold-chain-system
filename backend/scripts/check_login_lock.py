import redis

r = redis.Redis(host='localhost', port=6379, db=0, protocol=2)
keys = [k.decode() for k in r.keys('login:*')]
print('keys:', keys)
for k in keys:
    print(k, '=', r.get(k))
