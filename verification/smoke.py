#!/usr/bin/env python3
"""Smoke test on a disposable Bookpath database served through Nginx."""
import argparse
import concurrent.futures
import json
import os
import time
import urllib.error
import urllib.request
import uuid

parser = argparse.ArgumentParser()
parser.add_argument('--site', default='http://127.0.0.1:8088')
parser.add_argument('--timeout-order', action='store_true', help='Run with ORDER_EXPIRY_MINUTES=1 and ORDER_SWEEP_MS=2500')
parser.add_argument('--redis', action='store_true', help='Expect working Redis')
args = parser.parse_args()
site = args.site.rstrip('/')

def request(path, method='GET', body=None, token=None, expected=200, raw=False, headers=None):
    headers = {} if headers is None else dict(headers)
    if isinstance(body, dict):
        body = json.dumps(body).encode()
        headers['Content-Type'] = 'application/json'
    if token:
        headers['Authorization'] = 'Bearer ' + token
    req = urllib.request.Request(site + path, data=body, method=method, headers=headers)
    try:
        response = urllib.request.urlopen(req, timeout=10)
    except urllib.error.HTTPError as error:
        response = error
    with response:
        code, data = response.status, response.read()
    if expected is not None:
        assert code == expected, (path, code, data.decode(errors='replace')[:500])
    if raw:
        return data
    payload = json.loads(data)
    if code == 200:
        assert payload['code'] == 0, payload
        return payload['data']
    return payload['code']

root = '/api'
def api(path, *a, **kw):
    return request(root + path, *a, **kw)

def login(username, password):
    return api('/auth/login', 'POST', {'username':username,'password':password})['token']

def signup(prefix):
    username=prefix+uuid.uuid4().hex[:9]
    data={'username':username,'password':'ReaderTest123','nickname':'验收读者'}
    api('/auth/register','POST',data)
    assert api('/auth/register','POST',data,expected=409)==40901
    token=login(username,data['password'])
    return token, username

def address(token):
    return api('/addresses','POST',{'recipient':'验收读者','phone':'13800138000','detail':'江苏省南京市书径路 18 号','isDefault':True},token)[0]['id']

def item(stock):
    return {'categoryId':4,'title':'验收用书 '+uuid.uuid4().hex[:6],'author':'验证作者','publisher':'验证出版社',
        'summary':'隔离验证专用书目。','cover':'/covers/web.png','active':True,'featured':False,
        'variants':[{'label':'平装','price':31.25,'stock':stock,'active':True}]}

assert b'<div id="app">' in request('/goods/1',raw=True)
assert api('/health') == 'up'
assert api('/cart',expected=401)==40100
assert api('/auth/login','POST',{'username':'reader','password':'wrong'},expected=401)==40101
admin=login('admin',os.getenv('BOOKPATH_ADMIN_PASSWORD','AdminBook123'))
operator=login('operator',os.getenv('BOOKPATH_OPERATOR_PASSWORD','OpsBook123'))
reader, _ = signup('readerqa')
assert api('/admin/goods',token=reader,expected=403)==40300
assert api('/admin/goods','POST',item(2),operator,expected=403)==40300
api('/admin/goods',token=operator)
assert api('/me','PUT',{'nickname':'新昵称','phone':'13812345678'},reader)['nickname']=='新昵称'
print('PASS Nginx deep link, API proxy, register/login, DTO, profile, 401/403 and role permissions',flush=True)

categories=api('/categories')
assert len(categories)>=9
assert api('/goods?category=1&q=%E6%9E%97%E5%8D%97&size=1')['total']>=1
assert len(api('/goods/1')['variants'])>=2
assert api('/goods?size=51',expected=400)==40000
print('PASS two-level categories, author + category + paging, multi-SKU details',flush=True)

addr1=address(reader)
a2={'recipient':'备用','phone':'13900139000','detail':'旧址','isDefault':False}
returned=api('/addresses','POST',a2,reader)
addr2=next(a['id'] for a in returned if a['recipient']=='备用')
api(f'/addresses/{addr2}','PUT',{**a2,'detail':'新址'},reader)
assert api(f'/addresses/{addr2}/default','PUT',token=reader)[0]['id']==addr2
assert api(f'/addresses/{addr2}','DELETE',token=reader)[0]['id']==addr1
print('PASS address create, edit, set default, delete and automatic fallback',flush=True)

b=api('/admin/goods','POST',item(8),admin)
bid,sku_id=b['book']['id'],b['variants'][0]['id']
api(f'/admin/goods/{bid}/availability','PATCH',{'active':False},operator)
assert api(f'/goods/{bid}',expected=404)==40400
api(f'/admin/goods/{bid}/availability','PATCH',{'active':True},operator)
line=api('/cart','POST',{'skuId':sku_id,'quantity':1},reader)[0]
assert api(f'/cart/{line["id"]}','PATCH',{'quantity':2},reader)[0]['quantity']==2
assert not api('/cart/selection','PUT',{'selected':False},reader)[0]['selected']
assert api(f'/cart/{line["id"]}','PATCH',{'selected':True},reader)[0]['selected']
placed=api('/orders','POST',{'addressId':addr1},reader)['order']
assert placed['status']=='PENDING' and float(placed['total'])==62.50
assert api('/cart',token=reader)==[]
order=placed['id']
assert api(f'/orders/{order}/pay','POST',token=reader)['order']['status']=='PAID'
assert api(f'/admin/orders/{order}/ship','POST',token=operator,expected=403)==40300
assert api(f'/admin/orders/{order}/ship','POST',token=admin)['order']['status']=='SHIPPED'
assert api(f'/orders/{order}/complete','POST',token=reader)['order']['status']=='COMPLETED'
assert api(f'/orders/{order}',token=login('reader','ReadBook123'),expected=404)==40400
stats=api('/admin/dashboard',token=admin)
assert len(stats['daily'])==7 and any(s['orders'] and float(s['sales'])>=62.50 for s in stats['daily'])
assert any(s['title']==b['book']['title'] and s['units']>=2 for s in stats['ranking'])
print('PASS cart, transactional checkout, ownership, paid/ship/complete, real dashboard aggregates',flush=True)

r2,_=signup('readerqa'); addr_r2=address(r2)
limited=api('/admin/goods','POST',item(1),admin)
limit_id, limit_sku=limited['book']['id'],limited['variants'][0]['id']
for t in (r2,reader):
    api('/cart','POST',{'skuId':limit_sku,'quantity':1},t)
with concurrent.futures.ThreadPoolExecutor(2) as pool:
    a=pool.submit(api,'/orders','POST',{'addressId':addr1},reader,None)
    b=pool.submit(api,'/orders','POST',{'addressId':addr_r2},r2,None)
    result=[(a.result(),reader),(b.result(),r2)]
assert sum(isinstance(data,dict) for data,_ in result)==1 and sum(data==40902 for data,_ in result)==1, result
assert api(f'/goods/{limit_id}')['variants'][0]['stock']==0
winner,token=next((d,t) for d,t in result if isinstance(d,dict))
wid=winner['order']['id']
api(f'/orders/{wid}/cancel','POST',token=token)
assert api(f'/orders/{wid}/cancel','POST',token=token,expected=409)==40903
assert api(f'/goods/{limit_id}')['variants'][0]['stock']==1
print('PASS two concurrent accounts compete for one copy; one wins, cancellation restores exactly one',flush=True)

loser=next(t for d,t in result if d==40902)
left=api('/cart',token=loser)[0]
assert left['skuId']==limit_sku
api(f'/cart/{left["id"]}','DELETE',token=loser)

upload_boundary='bookpath-smoke-boundary'
def upload(content, extension, typ, expected):
    start=f'--{upload_boundary}\r\nContent-Disposition: form-data; name="file"; filename="cover.{extension}"\r\nContent-Type: {typ}\r\n\r\n'.encode()
    return api('/admin/upload','POST',start+content+f'\r\n--{upload_boundary}--\r\n'.encode(),admin,expected,
        headers={'Content-Type':f'multipart/form-data; boundary={upload_boundary}'})
cover=request('/covers/web.png',raw=True)
assert upload(b'not an image','png','image/png',415)==41500
assert upload(b'x'*(2*1024*1024+1),'png','image/png',413)==41300
path=upload(cover,'png','image/png',200)['url']
assert request(path,raw=True).startswith(b'\x89PNG\r\n\x1a\n')
print('PASS image upload, content validation, size limit and retrievable PNG',flush=True)

if args.redis:
    begin=api('/admin/cache/stats',token=admin)
    api('/goods/3'); api('/goods/3')
    hit=api('/admin/cache/stats',token=admin)
    assert hit['enabled'] and hit['hits']>begin['hits'] and hit['failures']==begin['failures'],hit
    api(f'/admin/goods/{limit_id}/availability','PATCH',{'active':False},admin)
    assert api(f'/goods/{limit_id}',expected=404)==40400
    api(f'/admin/goods/{limit_id}/availability','PATCH',{'active':True},admin)
    api(f'/goods/{limit_id}'); api(f'/goods/{limit_id}')
    done=api('/admin/cache/stats',token=admin)
    assert done['hits']>hit['hits'] and done['misses']>hit['misses'],done
    print(f'PASS Redis hits {begin["hits"]} → {done["hits"]}, misses {begin["misses"]} → {done["misses"]}, no fallback errors',flush=True)

if args.timeout_order:
    api('/cart','POST',{'skuId':limit_sku,'quantity':1},reader)
    due=api('/orders','POST',{'addressId':addr1},reader)['order']['id']
    expiry=time.monotonic()+80
    while time.monotonic()<expiry:
        status=api(f'/orders/{due}',token=reader)['order']['status']
        if status=='CANCELLED': break
        time.sleep(3)
    assert status=='CANCELLED' and api(f'/goods/{limit_id}')['variants'][0]['stock']==1
    print('PASS scheduled cancellation and stock recovery after expiry',flush=True)

update=item(1)
update['title']='验收已编辑'
update['cover']=path
update['variants'][0]['id']=limit_sku
edited=api(f'/admin/goods/{limit_id}','PUT',update,admin)
assert edited['book']['title']=='验收已编辑' and edited['book']['cover']==path
api(f'/admin/goods/{limit_id}','DELETE',token=admin)
assert api(f'/goods/{limit_id}',expected=404)==40400
print('PASS admin save with SKU preservation, uploaded cover, and logical deletion',flush=True)
