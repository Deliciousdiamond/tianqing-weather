#!/usr/bin/env python3
"""Build the offline city snapshot with strict province/country validation (development only)."""
import json, re, sys, time, urllib.parse, urllib.request, os, threading
from concurrent.futures import ThreadPoolExecutor
from pypinyin import lazy_pinyin

GROUPS = {
 "北京": ["北京"],
 "上海": ["上海"],
 "天津": ["天津"],
 "重庆": ["重庆"],
 "河北": ["石家庄","唐山","秦皇岛","邯郸","邢台","保定","张家口","承德","沧州","廊坊","衡水","崇礼|崇礼区"],
 "山西": ["太原","大同","阳泉","长治","晋城","朔州","晋中","运城","忻州","临汾","吕梁","平遥|平遥县"],
 "内蒙古": ["呼和浩特","包头","乌海","赤峰","通辽","鄂尔多斯","呼伦贝尔","巴彦淖尔","乌兰察布","乌兰浩特","锡林浩特","满洲里|满洲里市","二连浩特|二连浩特市","阿尔山|阿尔山市","额济纳|额济纳旗","阿拉善左旗|阿拉善左旗"],
 "辽宁": ["沈阳","大连","鞍山","抚顺","本溪","丹东","锦州","营口","阜新","辽阳","盘锦","铁岭","朝阳","葫芦岛"],
 "吉林": ["长春","吉林","四平","辽源","通化","白山","松原","白城","延吉"],
 "黑龙江": ["哈尔滨","齐齐哈尔","鸡西","鹤岗","双鸭山","大庆","伊春","佳木斯","七台河","牡丹江","黑河","绥化","加格达奇|加格达奇区","漠河|漠河市","抚远|抚远市"],
 "江苏": ["南京","无锡","徐州","常州","苏州","南通","连云港","淮安","盐城","扬州","镇江","泰州","宿迁"],
 "浙江": ["杭州","宁波","温州","嘉兴","湖州","绍兴","金华","衢州","舟山","台州","丽水"],
 "安徽": ["合肥","芜湖","蚌埠","淮南","马鞍山","淮北","铜陵","安庆","黄山","滁州","阜阳","宿州","六安","亳州","池州","宣城"],
 "福建": ["福州","厦门","莆田","三明","泉州","漳州","南平","龙岩","宁德","武夷山|武夷山市"],
 "江西": ["南昌","景德镇","萍乡","九江","新余","鹰潭","赣州","吉安","宜春","抚州","上饶","婺源|婺源县","井冈山|井冈山市"],
 "山东": ["济南","青岛","淄博","枣庄","东营","烟台","潍坊","济宁","泰安","威海","日照","临沂","德州","聊城","滨州","菏泽","曲阜|曲阜市"],
 "河南": ["郑州","开封","洛阳","平顶山","安阳","鹤壁","新乡","焦作","濮阳","许昌","漯河","三门峡","南阳","商丘","信阳","周口","驻马店","济源"],
 "湖北": ["武汉","黄石","十堰","宜昌","襄阳","鄂州","荆门","孝感","荆州","黄冈","咸宁","随州","恩施"],
 "湖南": ["长沙","株洲","湘潭","衡阳","邵阳","岳阳","常德","张家界","益阳","郴州","永州","怀化","娄底","吉首","凤凰|凤凰县"],
 "广东": ["广州","深圳","珠海","汕头","佛山","韶关","湛江","肇庆","江门","茂名","惠州","梅州","汕尾","河源","阳江","清远","东莞","中山","潮州","揭阳","云浮"],
 "广西": ["南宁","柳州","桂林","梧州","北海","防城港","钦州","贵港","玉林","百色","贺州","河池","来宾","崇左","阳朔|阳朔县","东兴|东兴市"],
 "海南": ["海口","三亚","三沙","儋州"],
 "四川": ["成都","自贡","攀枝花","泸州","德阳","绵阳","广元","遂宁","内江","乐山","南充","眉山","宜宾","广安","达州","雅安","巴中","资阳","马尔康","康定","西昌","九寨沟|九寨沟县","稻城|稻城县","色达|色达县","峨眉山|峨眉山市","都江堰|都江堰市"],
 "贵州": ["贵阳","六盘水","遵义","安顺","毕节","铜仁","凯里","都匀","兴义"],
 "云南": ["昆明","曲靖","玉溪","保山","昭通","丽江","普洱","临沧","楚雄","蒙自","文山","景洪","大理","芒市","泸水","香格里拉","瑞丽|瑞丽市","腾冲|腾冲市"],
 "西藏": ["拉萨","日喀则","昌都","林芝","山南","那曲","噶尔|噶尔县"],
 "陕西": ["西安","铜川","宝鸡","咸阳","渭南","延安","汉中","榆林","安康","商洛"],
 "甘肃": ["兰州","嘉峪关","金昌","白银","天水","武威","张掖","平凉","酒泉","庆阳","定西","陇南","临夏","合作","敦煌|敦煌市"],
 "青海": ["西宁","海东","海晏|海晏县","共和|共和县","德令哈","格尔木","玉树","玛沁|玛沁县"],
 "宁夏": ["银川","石嘴山","吴忠","固原","中卫"],
 "新疆": ["乌鲁木齐","克拉玛依","吐鲁番","哈密","昌吉","博乐","库尔勒","阿克苏","阿图什","喀什","和田","伊宁","塔城","阿勒泰","石河子","阿拉尔","图木舒克","五家渠","北屯","铁门关","双河","可克达拉","昆玉","胡杨河","新星","布尔津|布尔津县","库车|库车市"],
}

EXTRA_GROUPS = {
 "TW": ("台湾", ["台北|台北市|Taipei","新北|新北市|New Taipei","桃园|桃园市|Taoyuan","台中|台中市|Taichung","台南|台南市|Tainan","高雄|高雄市|Kaohsiung","基隆|基隆市|Keelung","新竹|新竹市|Hsinchu","嘉义|嘉义市|Chiayi","宜兰|宜兰县|Yilan","花莲|花莲县|Hualien","台东|台东县|Taitung"]),
 "HK": (None, ["香港|香港|Hong Kong"]),
 "MO": (None, ["澳门|澳门|Macau"]),
}

# English search aliases for names whose pinyin is not the common international spelling.
EN_OVERRIDE = {
 "石家庄":"Shijiazhuang","秦皇岛":"Qinhuangdao","邯郸":"Handan","邢台":"Xingtai","保定":"Baoding","张家口":"Zhangjiakou","承德":"Chengde","沧州":"Cangzhou","廊坊":"Langfang","衡水":"Hengshui",
 "呼和浩特":"Hohhot","包头":"Baotou","乌海":"Wuhai","赤峰":"Chifeng","通辽":"Tongliao","鄂尔多斯":"Ordos","呼伦贝尔":"Hulunbuir","巴彦淖尔":"Bayannur","乌兰察布":"Ulanqab","乌兰浩特":"Ulanhot","锡林浩特":"Xilinhot","满洲里":"Manzhouli","二连浩特":"Erenhot","阿尔山":"Arxan","额济纳":"Ejina","阿拉善左旗":"Alxa Left Banner",
 "沈阳":"Shenyang","大连":"Dalian","鞍山":"Anshan","抚顺":"Fushun","本溪":"Benxi","丹东":"Dandong","锦州":"Jinzhou","营口":"Yingkou","阜新":"Fuxin","辽阳":"Liaoyang","盘锦":"Panjin","铁岭":"Tieling","朝阳":"Chaoyang","葫芦岛":"Huludao",
 "长春":"Changchun","吉林":"Jilin","四平":"Siping","辽源":"Liaoyuan","通化":"Tonghua","白山":"Baishan","松原":"Songyuan","白城":"Baicheng","延吉":"Yanji",
 "哈尔滨":"Harbin","齐齐哈尔":"Qiqihar","鸡西":"Jixi","鹤岗":"Hegang","双鸭山":"Shuangyashan","大庆":"Daqing","伊春":"Yichun","佳木斯":"Jiamusi","七台河":"Qitaihe","牡丹江":"Mudanjiang","黑河":"Heihe","绥化":"Suihua","加格达奇":"Jiagedaqi","漠河":"Mohe","抚远":"Fuyuan",
 "连云港":"Lianyungang","淮安":"Huai'an","盐城":"Yancheng","扬州":"Yangzhou","镇江":"Zhenjiang","泰州":"Taizhou","宿迁":"Suqian",
 "宁波":"Ningbo","温州":"Wenzhou","嘉兴":"Jiaxing","湖州":"Huzhou","绍兴":"Shaoxing","金华":"Jinhua","衢州":"Quzhou","舟山":"Zhoushan","台州":"Taizhou","丽水":"Lishui",
 "合肥":"Hefei","芜湖":"Wuhu","蚌埠":"Bengbu","淮南":"Huainan","马鞍山":"Ma'anshan","淮北":"Huaibei","铜陵":"Tongling","安庆":"Anqing","黄山":"Huangshan","滁州":"Chuzhou","阜阳":"Fuyang","宿州":"Suzhou","六安":"Lu'an","亳州":"Bozhou","池州":"Chizhou","宣城":"Xuancheng",
 "福州":"Fuzhou","厦门":"Xiamen","莆田":"Putian","三明":"Sanming","泉州":"Quanzhou","漳州":"Zhangzhou","南平":"Nanping","龙岩":"Longyan","宁德":"Ningde","武夷山":"Wuyishan",
 "南昌":"Nanchang","景德镇":"Jingdezhen","萍乡":"Pingxiang","九江":"Jiujiang","新余":"Xinyu","鹰潭":"Yingtan","赣州":"Ganzhou","吉安":"Ji'an","宜春":"Yichun","抚州":"Fuzhou","上饶":"Shangrao","婺源":"Wuyuan","井冈山":"Jinggangshan",
 "济南":"Jinan","青岛":"Qingdao","淄博":"Zibo","枣庄":"Zaozhuang","东营":"Dongying","烟台":"Yantai","潍坊":"Weifang","济宁":"Jining","泰安":"Tai'an","威海":"Weihai","日照":"Rizhao","临沂":"Linyi","德州":"Dezhou","聊城":"Liaocheng","滨州":"Binzhou","菏泽":"Heze","曲阜":"Qufu",
 "郑州":"Zhengzhou","开封":"Kaifeng","洛阳":"Luoyang","平顶山":"Pingdingshan","安阳":"Anyang","鹤壁":"Hebi","新乡":"Xinxiang","焦作":"Jiaozuo","濮阳":"Puyang","许昌":"Xuchang","漯河":"Luohe","三门峡":"Sanmenxia","南阳":"Nanyang","商丘":"Shangqiu","信阳":"Xinyang","周口":"Zhoukou","驻马店":"Zhumadian","济源":"Jiyuan",
 "武汉":"Wuhan","黄石":"Huangshi","十堰":"Shiyan","宜昌":"Yichang","襄阳":"Xiangyang","鄂州":"Ezhou","荆门":"Jingmen","孝感":"Xiaogan","荆州":"Jingzhou","黄冈":"Huanggang","咸宁":"Xianning","随州":"Suizhou","恩施":"Enshi",
 "长沙":"Changsha","株洲":"Zhuzhou","湘潭":"Xiangtan","衡阳":"Hengyang","邵阳":"Shaoyang","岳阳":"Yueyang","常德":"Changde","张家界":"Zhangjiajie","益阳":"Yiyang","郴州":"Chenzhou","永州":"Yongzhou","怀化":"Huaihua","娄底":"Loudi","吉首":"Jishou","凤凰":"Fenghuang",
 "广州":"Guangzhou","深圳":"Shenzhen","珠海":"Zhuhai","汕头":"Shantou","佛山":"Foshan","韶关":"Shaoguan","湛江":"Zhanjiang","肇庆":"Zhaoqing","江门":"Jiangmen","茂名":"Maoming","惠州":"Huizhou","梅州":"Meizhou","汕尾":"Shanwei","河源":"Heyuan","阳江":"Yangjiang","清远":"Qingyuan","东莞":"Dongguan","中山":"Zhongshan","潮州":"Chaozhou","揭阳":"Jieyang","云浮":"Yunfu",
 "南宁":"Nanning","柳州":"Liuzhou","桂林":"Guilin","梧州":"Wuzhou","北海":"Beihai","防城港":"Fangchenggang","钦州":"Qinzhou","贵港":"Guigang","玉林":"Yulin","百色":"Baise","贺州":"Hezhou","河池":"Hechi","来宾":"Laibin","崇左":"Chongzuo","阳朔":"Yangshuo","东兴":"Dongxing",
 "海口":"Haikou","三亚":"Sanya","三沙":"Sansha","儋州":"Danzhou",
 "成都":"Chengdu","自贡":"Zigong","攀枝花":"Panzhihua","泸州":"Luzhou","德阳":"Deyang","绵阳":"Mianyang","广元":"Guangyuan","遂宁":"Suining","内江":"Neijiang","乐山":"Leshan","南充":"Nanchong","眉山":"Meishan","宜宾":"Yibin","广安":"Guang'an","达州":"Dazhou","雅安":"Ya'an","巴中":"Bazhong","资阳":"Ziyang","马尔康":"Barkam","康定":"Kangding","西昌":"Xichang","九寨沟":"Jiuzhaigou","稻城":"Daocheng","色达":"Seda","峨眉山":"Emeishan","都江堰":"Dujiangyan",
 "贵阳":"Guiyang","六盘水":"Liupanshui","遵义":"Zunyi","安顺":"Anshun","毕节":"Bijie","铜仁":"Tongren","凯里":"Kaili","都匀":"Duyun","兴义":"Xingyi",
 "昆明":"Kunming","曲靖":"Qujing","玉溪":"Yuxi","保山":"Baoshan","昭通":"Zhaotong","丽江":"Lijiang","普洱":"Pu'er","临沧":"Lincang","楚雄":"Chuxiong","蒙自":"Mengzi","文山":"Wenshan","景洪":"Jinghong","大理":"Dali","芒市":"Mangshi","泸水":"Lushui","香格里拉":"Shangri-La","瑞丽":"Ruili","腾冲":"Tengchong",
 "拉萨":"Lhasa","日喀则":"Shigatse","昌都":"Qamdo","林芝":"Nyingchi","山南":"Shannan","那曲":"Nagqu","噶尔":"Gar",
 "西安":"Xi'an","铜川":"Tongchuan","宝鸡":"Baoji","咸阳":"Xianyang","渭南":"Weinan","延安":"Yan'an","汉中":"Hanzhong","榆林":"Yulin","安康":"Ankang","商洛":"Shangluo",
 "兰州":"Lanzhou","嘉峪关":"Jiayuguan","金昌":"Jinchang","白银":"Baiyin","天水":"Tianshui","武威":"Wuwei","张掖":"Zhangye","平凉":"Pingliang","酒泉":"Jiuquan","庆阳":"Qingyang","定西":"Dingxi","陇南":"Longnan","临夏":"Linxia","合作":"Hezuo","敦煌":"Dunhuang",
 "西宁":"Xining","海东":"Haidong","海晏":"Haiyan","共和":"Gonghe","德令哈":"Delingha","格尔木":"Golmud","玉树":"Yushu","玛沁":"Maqin",
 "银川":"Yinchuan","石嘴山":"Shizuishan","吴忠":"Wuzhong","固原":"Guyuan","中卫":"Zhongwei",
 "乌鲁木齐":"Urumqi","克拉玛依":"Karamay","吐鲁番":"Turpan","哈密":"Hami","昌吉":"Changji","博乐":"Bole","库尔勒":"Korla","阿克苏":"Aksu","阿图什":"Artux","喀什":"Kashgar","和田":"Hotan","伊宁":"Yining","塔城":"Tacheng","阿勒泰":"Altay","石河子":"Shihezi","阿拉尔":"Aral","图木舒克":"Tumxuk","五家渠":"Wujiaqu","北屯":"Beitun","铁门关":"Tiemenguan","双河":"Shuanghe","可克达拉":"Kokdala","昆玉":"Kunyu","胡杨河":"Huyanghe","新星":"Xinxing","布尔津":"Burqin","库车":"Kuqa",
}

INTL = {
 "东京":("Tokyo","JP"),"大阪":("Osaka","JP"),"京都":("Kyoto","JP"),"札幌":("Sapporo","JP"),"福冈":("Fukuoka","JP"),"冲绳":("Naha","JP"),
 "首尔":("Seoul","KR"),"釜山":("Busan","KR"),"济州":("Jeju","KR"),"新加坡":("Singapore","SG"),"曼谷":("Bangkok","TH"),"清迈":("Chiang Mai","TH"),"普吉":("Phuket","TH"),
 "吉隆坡":("Kuala Lumpur","MY"),"亚庇":("Kota Kinabalu","MY"),"雅加达":("Jakarta","ID"),"巴厘岛":("Denpasar","ID"),"马尼拉":("Manila","PH"),"河内":("Hanoi","VN"),
 "胡志明市":("Ho Chi Minh City","VN"),"岘港":("Da Nang","VN"),"迪拜":("Dubai","AE"),"阿布扎比":("Abu Dhabi","AE"),"孟买":("Mumbai","IN"),"新德里":("New Delhi","IN"),
 "班加罗尔":("Bengaluru","IN"),"莫斯科":("Moscow","RU"),"圣彼得堡":("Saint Petersburg","RU"),"伦敦":("London","GB"),"曼彻斯特":("Manchester","GB"),"爱丁堡":("Edinburgh","GB"),
 "巴黎":("Paris","FR"),"尼斯":("Nice","FR"),"柏林":("Berlin","DE"),"慕尼黑":("Munich","DE"),"法兰克福":("Frankfurt","DE"),"罗马":("Rome","IT"),"米兰":("Milan","IT"),"威尼斯":("Venice","IT"),
 "马德里":("Madrid","ES"),"巴塞罗那":("Barcelona","ES"),"阿姆斯特丹":("Amsterdam","NL"),"布鲁塞尔":("Brussels","BE"),"维也纳":("Vienna","AT"),"苏黎世":("Zurich","CH"),"日内瓦":("Geneva","CH"),
 "斯德哥尔摩":("Stockholm","SE"),"哥本哈根":("Copenhagen","DK"),"奥斯陆":("Oslo","NO"),"赫尔辛基":("Helsinki","FI"),"雷克雅未克":("Reykjavik","IS"),"布拉格":("Prague","CZ"),
 "布达佩斯":("Budapest","HU"),"雅典":("Athens","GR"),"里斯本":("Lisbon","PT"),"伊斯坦布尔":("Istanbul","TR"),"纽约":("New York","US"),"洛杉矶":("Los Angeles","US"),"旧金山":("San Francisco","US"),
 "芝加哥":("Chicago","US"),"西雅图":("Seattle","US"),"波士顿":("Boston","US"),"华盛顿":("Washington","US"),"拉斯维加斯":("Las Vegas","US"),"迈阿密":("Miami","US"),"檀香山":("Honolulu","US"),
 "多伦多":("Toronto","CA"),"温哥华":("Vancouver","CA"),"蒙特利尔":("Montreal","CA"),"墨西哥城":("Mexico City","MX"),"坎昆":("Cancun","MX"),"圣保罗":("Sao Paulo","BR"),
 "里约热内卢":("Rio de Janeiro","BR"),"布宜诺斯艾利斯":("Buenos Aires","AR"),"利马":("Lima","PE"),"圣地亚哥":("Santiago","CL"),"悉尼":("Sydney","AU"),"墨尔本":("Melbourne","AU"),
 "布里斯班":("Brisbane","AU"),"珀斯":("Perth","AU"),"奥克兰":("Auckland","NZ"),"皇后镇":("Queenstown","NZ"),"开罗":("Cairo","EG"),"开普敦":("Cape Town","ZA"),"约翰内斯堡":("Johannesburg","ZA"),
 "内罗毕":("Nairobi","KE"),"马拉喀什":("Marrakech","MA")
}

CACHE_PATH = "scripts/.geocode_cache.json"
_cache = {}
try:
    _cache = json.load(open(CACHE_PATH, encoding="utf-8"))
except Exception:
    _cache = {}
_cache_lock = threading.Lock()
UA = "TianQingWeather-CityBuilder/2.0 (https://github.com/Deliciousdiamond/tianqing-weather)"

def find_in_cache(key):
    with _cache_lock:
        return _cache.get(key)

def put_cache(key, value):
    with _cache_lock:
        _cache[key] = value

def save_cache():
    with _cache_lock:
        snapshot = dict(_cache)
    tmp = CACHE_PATH + ".tmp"
    with open(tmp, "w", encoding="utf-8") as f:
        json.dump(snapshot, f, ensure_ascii=False)
    os.replace(tmp, CACHE_PATH)

def api(name, lang="zh", count=20):
    key = f"{lang}|{count}|{name}"
    cached = find_in_cache(key)
    if cached is not None:
        return cached
    q = urllib.parse.urlencode({"name": name, "count": count, "language": lang, "format": "json"})
    for attempt in range(3):
        try:
            req = urllib.request.Request("https://geocoding-api.open-meteo.com/v1/search?" + q, headers={"User-Agent": UA})
            with urllib.request.urlopen(req, timeout=20) as r:
                rs = json.load(r).get("results") or []
            put_cache(key, rs)
            time.sleep(0.06)
            return rs
        except Exception:
            time.sleep(0.6 * (attempt + 1))
    put_cache(key, [])
    return []

def get_localized(gid, lang):
    key = f"get|{lang}|{gid}"
    cached = find_in_cache(key)
    if cached is not None:
        return cached
    try:
        req = urllib.request.Request(f"https://geocoding-api.open-meteo.com/v1/get?id={gid}&language={lang}", headers={"User-Agent": UA})
        with urllib.request.urlopen(req, timeout=15) as r:
            d = json.load(r)
        put_cache(key, d)
        return d
    except Exception:
        put_cache(key, None)
        return None

TRAD = {"臺":"台","灣":"湾","內":"内","爾":"尔","薩":"萨","維":"维","魯":"鲁","廣":"广","東":"东","西":"西","藏":"藏","疆":"疆","蒙":"蒙","寧":"宁","夏":"夏","遼":"辽","陝":"陕","貴":"贵","雲":"云","龍":"龙","門":"门","馬":"马","來":"来"}
def norm_admin(s):
    if not s:
        return ""
    s = s.strip()
    for a,b in TRAD.items(): s = s.replace(a,b)
    s = s.replace(" ", "").replace("　", "")
    return s

def admin_matches(admin1, expected):
    if expected is None:
        return True
    a = norm_admin(admin1)
    e = norm_admin(expected)
    return bool(a) and e in a

def feat_rank(feat):
    if feat == "PPLC": return 6
    if feat == "PPLA": return 5
    if feat == "PPLA2": return 4
    if feat == "PPLA3": return 3
    if feat == "PPLA4": return 2
    if feat == "PPL": return 1
    return 0

def is_good_place(r):
    feat = r.get("feature_code") or ""
    if not feat.startswith("PPL") or feat == "PPLX":
        return False
    name = (r.get("name") or "").lower()
    bad = ["airport","heliport","air base","airbase","air force","station","airfield","hospital"]
    return not any(k in name for k in bad)

def norm_name(s):
    s = (s or "").lower().strip()
    s = re.sub(r"(市|县|区|旗)$", "", s)
    return s.replace("’", "'").replace(" ", "")

def choose(cands, display, query, fullquery, expected_cc, expected_admin):
    picked = []
    for r in cands:
        if not is_good_place(r): continue
        if (r.get("country_code") or "") != expected_cc: continue
        if not admin_matches(r.get("admin1") or "", expected_admin): continue
        names = {norm_name(r.get("name")), norm_name(display), norm_name(query), norm_name(fullquery)}
        exact = 1 if norm_name(r.get("name")) in names else 0
        score = (exact, feat_rank(r.get("feature_code") or ""), int(r.get("population") or 0))
        picked.append((score, r))
    if not picked: return None
    picked.sort(key=lambda t: t[0], reverse=True)
    return picked[0][1]

def build_search_queries(entry):
    parts = entry.split("|")
    display = parts[0]
    fullquery = parts[1] if len(parts) > 1 and parts[1] else display + "市"
    en_override = parts[2] if len(parts) > 2 and parts[2] else EN_OVERRIDE.get(display)
    py = "".join(lazy_pinyin(display)).lower()
    queries = []
    def add(q, lang="zh"):
        q = (q or "").strip()
        if q and (q, lang) not in queries:
            queries.append((q, lang))
    add(fullquery, "zh")
    add(display, "zh")
    add(py, "zh")
    if en_override:
        add(en_override, "zh")
        add(en_override, "en")
    add(py, "en")
    return display, fullquery, en_override, py, queries

def result_row(r, display, name_en, pinyin, expected_cc, expected_admin, country_override=None, admin_override=None):
    country = country_override if country_override is not None else (r.get("country") or "")
    admin = admin_override if admin_override is not None else (r.get("admin1") or "")
    if expected_cc == "CN":
        country = "中国"
    return {
        "id": "g" + str(r.get("id")),
        "name": display,
        "nameEn": name_en,
        "pinyin": pinyin,
        "admin": admin,
        "country": country,
        "countryCode": expected_cc,
        "lat": round(float(r.get("latitude")), 4),
        "lon": round(float(r.get("longitude")), 4),
        "timezone": r.get("timezone") or "",
        "population": int(r.get("population") or 0),
        "geocodeId": r.get("id"),
    }

def solve_entry(task):
    kind, country_cc, expected_admin, entry = task
    display, fullquery, en_override, py, queries = build_search_queries(entry)
    if kind == "intl":
        en, cc = INTL[display]
        en_override = en
        queries = [(en, "zh"), (en, "en")]
        expected_admin = None
        expected_cc = cc
    else:
        expected_cc = country_cc
    for q, lang in queries:
        cands = api(q, lang, 20)
        if kind == "intl":
            # For international entries we know the country, but display names differ from the English query.
            chosen = choose(cands, en_override, q, en_override, expected_cc, None)
        else:
            chosen = choose(cands, display, q, fullquery, expected_cc, expected_admin)
        if not chosen:
            continue
        data = chosen
        admin = chosen.get("admin1") or ""
        country = chosen.get("country") or ""
        if lang == "en":
            zh = get_localized(chosen.get("id"), "zh")
            en = get_localized(chosen.get("id"), "en")
            if kind != "intl" and not admin_matches((zh or {}).get("admin1") or "", expected_admin):
                continue
            if zh:
                admin = zh.get("admin1") or admin
                country = zh.get("country") or country
                data = dict(chosen)
                data.update({k: zh.get(k, data.get(k)) for k in ("latitude","longitude","timezone","population","feature_code","country_code")})
            if en and kind == "intl":
                country_name = en.get("country") or country
                # keep the Chinese country name; only use the English name for nameEn
        if kind == "intl":
            name_en = en_override
            pinyin = "".join(lazy_pinyin(display)).lower()
            row = result_row(data, display, name_en, pinyin, expected_cc, expected_admin)
        else:
            name_en = en_override if en_override else (lazy_pinyin(display)[0].capitalize() if len(lazy_pinyin(display)) == 1 else "".join(lazy_pinyin(display)).capitalize())
            pinyin = py
            if country_cc == "CN":
                row = result_row(data, display, name_en, pinyin, expected_cc, expected_admin)
            else:
                override_country = {"TW": "中国台湾", "HK": "中国香港", "MO": "中国澳门"}.get(country_cc)
                row = result_row(data, display, name_en if name_en else en_override or "", pinyin, expected_cc, expected_admin, country_override=override_country)
        if not row["timezone"]:
            row["timezone"] = "Asia/Shanghai" if expected_cc in ("CN","HK","MO","TW") else "UTC"
        return display, row, f"{q}/{lang}"
    return display, None, None

def all_tasks():
    tasks = []
    for province, entries in GROUPS.items():
        for e in entries:
            tasks.append(("domestic", "CN", province, e))
    for cc, (admin, entries) in EXTRA_GROUPS.items():
        for e in entries:
            tasks.append(("domestic", cc, admin, e))
    for display in INTL:
        tasks.append(("intl", None, None, display))
    return tasks

def main():
    only = None
    if "--only" in sys.argv:
        only = set(sys.argv[sys.argv.index("--only") + 1].split(","))
    tasks = all_tasks()
    if only:
        tasks = [t for t in tasks if t[3].split("|")[0] in only]
    results = {}
    failures = []
    with ThreadPoolExecutor(max_workers=4) as pool:
        for n, (display, row, used) in enumerate(pool.map(solve_entry, tasks), 1):
            if row is None:
                failures.append(display)
            else:
                results[display] = row
                if only:
                    print("OK", display, "<==", used, "|", row["name"], "|", row["admin"], "|", row["country"], "|", row["lat"], row["lon"], "|", row["nameEn"], "|", row["id"])
            if n % 25 == 0:
                print(f"progress {n}/{len(tasks)} ok={len(results)} fail={len(failures)}", file=sys.stderr, flush=True)
    save_cache()
    if only:
        print("FAILED", failures)
        return
    # drop entries duplicated by geoname id, keeping curated order
    seen = set(); final = []
    for task in tasks:
        display = task[3].split("|")[0]
        row = results.get(display)
        if not row or row["id"] in seen: continue
        seen.add(row["id"]); final.append(row)
    out = {"source":"Open-Meteo Geocoding snapshot with province/country validation (development-time build)","count":len(final),"cities":final}
    tmp = "app/res/raw/cities.json.tmp"
    with open(tmp, "w", encoding="utf-8") as f:
        json.dump(out, f, ensure_ascii=False, separators=(",", ":"))
    # validate before swapping
    with open(tmp, encoding="utf-8") as f:
        check = json.load(f)
    if len(check["cities"]) < 400:
        print("refusing to replace: only", len(check["cities"]), "cities", file=sys.stderr)
        return
    os.replace(tmp, "app/res/raw/cities.json")
    hot = ["北京","上海","广州","深圳","成都","杭州","重庆","武汉","西安","南京","长沙","青岛","厦门","三亚","哈尔滨","乌鲁木齐","拉萨","香港","台北","东京","首尔","新加坡","纽约","伦敦","巴黎","悉尼"]
    names = {c["name"] for c in final}
    missing_hot = [h for h in hot if h not in names]
    seeds = [results[n] for n in ["北京","上海","广州","深圳","成都"] if n in results]
    with open("scripts/seed_cities.json", "w", encoding="utf-8") as f:
        json.dump(seeds, f, ensure_ascii=False, indent=2)
    print(f"DONE cities={len(final)} failed={len(failures)} missing_hot={missing_hot}")
    print("FAILED:", failures)
    for n in ["上海","淮南","益阳","铜仁","香格里拉","九寨沟","Cancun","坎昆","儋州","峨眉山","昆玉","晋中","临夏","七台河","拉萨","乌鲁木齐"]:
        if n in results:
            r=results[n]; print("CHECK", n, "=>", r["admin"], r["country"], r["lat"], r["lon"], r["id"], r["nameEn"])

if __name__ == "__main__":
    main()
