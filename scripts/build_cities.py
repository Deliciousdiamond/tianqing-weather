#!/usr/bin/env python3
"""Build the bundled offline city snapshots (development-time only).
The generated app/res/raw/cities.json is committed; the APK never needs network for this data."""
import json, re, time, urllib.parse, urllib.request, sys, os, threading
from concurrent.futures import ThreadPoolExecutor
from pypinyin import lazy_pinyin

CN_BASE = """
北京 上海 天津 重庆
石家庄 唐山 秦皇岛 邯郸 邢台 保定 张家口 承德 沧州 廊坊 衡水
太原 大同 阳泉 长治 晋城 朔州 晋中 运城 忻州 临汾 吕梁
呼和浩特 包头 乌海 赤峰 通辽 鄂尔多斯 呼伦贝尔 巴彦淖尔 乌兰察布 乌兰浩特 锡林浩特
沈阳 大连 鞍山 抚顺 本溪 丹东 锦州 营口 阜新 辽阳 盘锦 铁岭 朝阳 葫芦岛
长春 吉林 四平 辽源 通化 白山 松原 白城 延吉
哈尔滨 齐齐哈尔 鸡西 鹤岗 双鸭山 大庆 伊春 佳木斯 七台河 牡丹江 黑河 绥化 加格达奇
南京 无锡 徐州 常州 苏州 南通 连云港 淮安 盐城 扬州 镇江 泰州 宿迁
杭州 宁波 温州 嘉兴 湖州 绍兴 金华 衢州 舟山 台州 丽水
合肥 芜湖 蚌埠 淮南 马鞍山 淮北 铜陵 安庆 黄山 滁州 阜阳 宿州 六安 亳州 池州 宣城
福州 厦门 莆田 三明 泉州 漳州 南平 龙岩 宁德
南昌 景德镇 萍乡 九江 新余 鹰潭 赣州 吉安 宜春 抚州 上饶
济南 青岛 淄博 枣庄 东营 烟台 潍坊 济宁 泰安 威海 日照 临沂 德州 聊城 滨州 菏泽
郑州 开封 洛阳 平顶山 安阳 鹤壁 新乡 焦作 濮阳 许昌 漯河 三门峡 南阳 商丘 信阳 周口 驻马店 济源
武汉 黄石 十堰 宜昌 襄阳 鄂州 荆门 孝感 荆州 黄冈 咸宁 随州 恩施
长沙 株洲 湘潭 衡阳 邵阳 岳阳 常德 张家界 益阳 郴州 永州 怀化 娄底 吉首
广州 深圳 珠海 汕头 佛山 韶关 湛江 肇庆 江门 茂名 惠州 梅州 汕尾 河源 阳江 清远 东莞 中山 潮州 揭阳 云浮
南宁 柳州 桂林 梧州 北海 防城港 钦州 贵港 玉林 百色 贺州 河池 来宾 崇左
海口 三亚 三沙 儋州
成都 自贡 攀枝花 泸州 德阳 绵阳 广元 遂宁 内江 乐山 南充 眉山 宜宾 广安 达州 雅安 巴中 资阳 马尔康 康定 西昌
贵阳 六盘水 遵义 安顺 毕节 铜仁 凯里 都匀 兴义
昆明 曲靖 玉溪 保山 昭通 丽江 普洱 临沧 楚雄 蒙自 文山 景洪 大理 芒市 泸水 香格里拉
拉萨 日喀则 昌都 林芝 山南 那曲 噶尔
西安 铜川 宝鸡 咸阳 渭南 延安 汉中 榆林 安康 商洛
兰州 嘉峪关 金昌 白银 天水 武威 张掖 平凉 酒泉 庆阳 定西 陇南 临夏 合作
西宁 海东 海晏 共和 德令哈 格尔木 玉树 玛沁
银川 石嘴山 吴忠 固原 中卫
乌鲁木齐 克拉玛依 吐鲁番 哈密 昌吉 博乐 库尔勒 阿克苏 阿图什 喀什 和田 伊宁 塔城 阿勒泰 石河子 阿拉尔 图木舒克 五家渠 北屯 铁门关 双河 可克达拉 昆玉 胡杨河 新星
""".split()
CN_EXTRA_FULL = ["平遥县","阳朔县","婺源县","凤凰县","九寨沟县","稻城县","色达县","布尔津县","额济纳旗","阿尔山市","满洲里市","二连浩特市","武夷山市","峨眉山市","井冈山市","曲阜市","都江堰市","崇礼区","阿拉善左旗","漠河市","抚远市","满洲里市","东兴市","瑞丽市","腾冲市","敦煌市","喀什市","库车市","伊宁市","阿勒泰市","张家界市"]
TW_BASE = ["台北","新北","桃园","台中","台南","高雄","基隆","新竹","嘉义","宜兰","花莲","台东"]
TW_EN = {"台北":"Taipei","新北":"New Taipei","桃园":"Taoyuan","台中":"Taichung","台南":"Tainan","高雄":"Kaohsiung","基隆":"Keelung","新竹":"Hsinchu","嘉义":"Chiayi","宜兰":"Yilan","花莲":"Hualien","台东":"Taitung"}
HK_MO = {"香港":"Hong Kong","澳门":"Macau"}

INTL = {
 "东京":"Tokyo","大阪":"Osaka","京都":"Kyoto","札幌":"Sapporo","福冈":"Fukuoka","冲绳":"Naha",
 "首尔":"Seoul","釜山":"Busan","济州":"Jeju","新加坡":"Singapore","曼谷":"Bangkok","清迈":"Chiang Mai","普吉":"Phuket",
 "吉隆坡":"Kuala Lumpur","亚庇":"Kota Kinabalu","雅加达":"Jakarta","巴厘岛":"Denpasar","马尼拉":"Manila","河内":"Hanoi",
 "胡志明市":"Ho Chi Minh City","岘港":"Da Nang","迪拜":"Dubai","阿布扎比":"Abu Dhabi","孟买":"Mumbai","新德里":"New Delhi",
 "班加罗尔":"Bengaluru","莫斯科":"Moscow","圣彼得堡":"Saint Petersburg","伦敦":"London","曼彻斯特":"Manchester","爱丁堡":"Edinburgh",
 "巴黎":"Paris","尼斯":"Nice","柏林":"Berlin","慕尼黑":"Munich","法兰克福":"Frankfurt","罗马":"Rome","米兰":"Milan","威尼斯":"Venice",
 "马德里":"Madrid","巴塞罗那":"Barcelona","阿姆斯特丹":"Amsterdam","布鲁塞尔":"Brussels","维也纳":"Vienna","苏黎世":"Zurich","日内瓦":"Geneva",
 "斯德哥尔摩":"Stockholm","哥本哈根":"Copenhagen","奥斯陆":"Oslo","赫尔辛基":"Helsinki","雷克雅未克":"Reykjavik","布拉格":"Prague",
 "布达佩斯":"Budapest","雅典":"Athens","里斯本":"Lisbon","伊斯坦布尔":"Istanbul","纽约":"New York","洛杉矶":"Los Angeles","旧金山":"San Francisco",
 "芝加哥":"Chicago","西雅图":"Seattle","波士顿":"Boston","华盛顿":"Washington","拉斯维加斯":"Las Vegas","迈阿密":"Miami","檀香山":"Honolulu",
 "多伦多":"Toronto","温哥华":"Vancouver","蒙特利尔":"Montreal","墨西哥城":"Mexico City","坎昆":"Cancun","圣保罗":"Sao Paulo",
 "里约热内卢":"Rio de Janeiro","布宜诺斯艾利斯":"Buenos Aires","利马":"Lima","圣地亚哥":"Santiago","悉尼":"Sydney","墨尔本":"Melbourne",
 "布里斯班":"Brisbane","珀斯":"Perth","奥克兰":"Auckland","皇后镇":"Queenstown","开罗":"Cairo","开普敦":"Cape Town","约翰内斯堡":"Johannesburg",
 "内罗毕":"Nairobi","马拉喀什":"Marrakech"
}
EXPECTED_CC = {"台北":"TW","新北":"TW","桃园":"TW","台中":"TW","台南":"TW","高雄":"TW","基隆":"TW","新竹":"TW","嘉义":"TW","宜兰":"TW","花莲":"TW","台东":"TW","香港":"HK","澳门":"MO"}
CACHE_PATH = "scripts/.geocode_cache.json"
_cache = json.load(open(CACHE_PATH, encoding="utf-8")) if os.path.exists(CACHE_PATH) else {}
_cache_lock = threading.Lock()
UA = "TianQingWeather-CityBuilder/1.0 (https://github.com/Deliciousdiamond/tianqing-weather)"

def api(name, lang="zh", count=8):
    key = f"{lang}|{count}|{name}"
    with _cache_lock:
        if key in _cache:
            return _cache[key]
    q = urllib.parse.urlencode({"name": name, "count": count, "language": lang, "format": "json"})
    last = None
    for attempt in range(3):
        try:
            req = urllib.request.Request("https://geocoding-api.open-meteo.com/v1/search?" + q, headers={"User-Agent": UA})
            with urllib.request.urlopen(req, timeout=20) as r:
                rs = json.load(r).get("results") or []
            with _cache_lock:
                _cache[key] = rs
            time.sleep(0.08)
            return rs
        except Exception as e:
            last = e
            time.sleep(0.8 * (attempt + 1))
    with _cache_lock:
        _cache[key] = []
    return []

def is_place(r):
    f = r.get("feature_code") or ""
    return f.startswith("PPL")

def choose(rs, cc, query_name, base):
    cands = [r for r in rs if r.get("country_code") == cc and is_place(r)]
    if not cands:
        return None
    def score(r):
        n = r.get("name") or ""
        exact = 1 if n in (query_name, base) else 0
        # prefer admin seats / capitals and larger populations when the name is close
        feat = r.get("feature_code") or ""
        fs = 5 if feat == "PPLC" else 4 if feat.startswith("PPLA") else 3 if feat == "PPL" else 1
        # avoid airport-like names
        bad = 1 if any(k in n.lower() for k in ["airport", "heliport", "air base", "station"]) else 0
        return (bad == 0, exact, fs, r.get("population") or 0)
    return sorted(cands, key=score, reverse=True)[0]

def localized_get(geoname_id, lang):
    key = f"get|{lang}|{geoname_id}"
    with _cache_lock:
        if key in _cache:
            return _cache[key]
    try:
        req = urllib.request.Request(f"https://geocoding-api.open-meteo.com/v1/get?id={geoname_id}&language={lang}", headers={"User-Agent": UA})
        with urllib.request.urlopen(req, timeout=15) as r:
            d = json.load(r)
        with _cache_lock:
            _cache[key] = d
        return d
    except Exception:
        with _cache_lock:
            _cache[key] = None
        return None

def strip_admin_name(display, query_name):
    # The snapshot's display name is curated, no suffix stripping at runtime needed.
    return display

def result_from(r, display, fallback_en, cc, admin=None, country=None, timezone=None, name_override=None):
    gid = r.get("id")
    if not gid:
        return None
    # Fetch a stable zipped record: admin/country/timezone from zh, English name from the search row or /get.
    return {
        "id": "g" + str(gid),
        "name": display,
        "nameEn": fallback_en or (r.get("name") or ""),
        "pinyin": "".join(lazy_pinyin(display if re.search(r"[\u4e00-\u9fff]", display) else fallback_en or "")).lower(),
        "admin": admin if admin is not None else (r.get("admin1") or ""),
        "country": country if country is not None else (r.get("country") or ""),
        "countryCode": cc,
        "lat": round(float(r.get("latitude")), 4),
        "lon": round(float(r.get("longitude")), 4),
        "timezone": timezone if timezone is not None else (r.get("timezone") or ""),
        "population": int(r.get("population") or 0),
        "geocodeId": gid,
    }

def clean_base(fullquery, display=None):
    if display:
        return display
    return re.sub(r"(市|县|区|旗)$", "", fullquery)

def lookup_domestic(display, fullquery, cc="CN"):
    base = clean_base(fullquery, display)
    py = "".join(lazy_pinyin(base)).lower()
    candidates = [fullquery]
    if fullquery != base:
        candidates.append(base)
    else:
        candidates.append(base + "市")
    candidates += [py, py + " city"]
    seen = set(); picked = None; used = None
    for q in candidates:
        q = q.strip()
        if not q or q in seen: continue
        seen.add(q)
        rs = api(q, "zh")
        chosen = choose(rs, cc, q, base)
        if chosen:
            picked, used = chosen, q
            break
    if not picked:
        return None, None
    en_name = None
    if cc == "CN":
        en = localized_get(picked.get("id"), "en")
        if en: en_name = en.get("name")
        zh = localized_get(picked.get("id"), "zh")
        if zh:
            picked = {**picked, **{k: zh.get(k, picked.get(k)) for k in ("name","admin1","country","timezone","latitude","longitude","population","feature_code")}}
    else:
        en = localized_get(picked.get("id"), "en")
        if en: en_name = en.get("name")
    # Prefer a clean curated display; admin from zh.
    admin = picked.get("admin1") or ""
    country = picked.get("country") or ("中国" if cc == "CN" else "")
    row = result_from(picked, display, en_name or base, cc, admin=admin, country=country, timezone=picked.get("timezone"))
    return row, used

def lookup_intl(display, en_query):
    rs = api(en_query, "en", 8)
    # Pick the largest place with that English name, preferring capital/admin seats.
    cands = [r for r in rs if is_place(r)]
    if not cands:
        rs = api(en_query, "zh", 8)
        cands = [r for r in rs if is_place(r)]
    if not cands:
        return None, None
    def score(r):
        n = (r.get("name") or "").lower()
        exact = 1 if n == en_query.lower() else 0
        feat = r.get("feature_code") or ""
        fs = 5 if feat == "PPLC" else 4 if feat.startswith("PPLA") else 3 if feat == "PPL" else 1
        # Prefer English-speaking/search-matching country for famous names
        return (exact, fs, r.get("population") or 0)
    chosen = sorted(cands, key=score, reverse=True)[0]
    cc = chosen.get("country_code") or ""
    # Chinese localization for admin/country
    zh = localized_get(chosen.get("id"), "zh") or {}
    country = zh.get("country") or chosen.get("country") or ""
    admin = zh.get("admin1") or chosen.get("admin1") or ""
    en = localized_get(chosen.get("id"), "en") or chosen
    row = result_from(chosen, display, en.get("name") or en_query, cc, admin=admin, country=country, timezone=chosen.get("timezone"))
    return row, en_query

def add_row(rows, used_ids, row, used, source):
    if not row:
        return False
    key = row["id"]
    if key in used_ids:
        return False
    used_ids.add(key); rows.append(row)
    return True

def main():
    tasks = []
    for b in CN_BASE:
        tasks.append(("cn", b, b + "市"))
    for f in CN_EXTRA_FULL:
        tasks.append(("cn", clean_base(f), f))
    for b in TW_BASE:
        tasks.append(("cn", b, b + "市"))
    for b, en in HK_MO.items():
        tasks.append(("hkmo", b, en))
    for b, en in INTL.items():
        tasks.append(("intl", b, en))
    # de-dup full query while preserving curated displays
    uniq = []; seen_full = set()
    for kind, display, query in tasks:
        k = display + "|" + query
        if k in seen_full: continue
        seen_full.add(k); uniq.append((kind, display, query))

    def work(t):
        kind, display, query = t
        try:
            if kind == "intl":
                row, used = lookup_intl(display, query)
            elif kind == "hkmo":
                # Try Chinese local name first, then English
                cc = EXPECTED_CC[display]
                rs = api(display, "zh", 8)
                r = choose(rs, cc, display, display)
                if not r:
                    rs = api(query, "en", 8)
                    r = choose(rs, cc, query, display)
                if not r:
                    return display, kind, None, None
                en = localized_get(r.get("id"), "en") or {}
                zh = localized_get(r.get("id"), "zh") or {}
                country = zh.get("country") or r.get("country") or ""
                admin = zh.get("admin1") or r.get("admin1") or ""
                row = result_from(r, display, en.get("name") or query, cc, admin=admin, country=country, timezone=r.get("timezone"))
                used = display
            else:
                cc = EXPECTED_CC.get(display, "CN")
                row, used = lookup_domestic(display, query, cc)
            return display, kind, row, used
        except Exception as exc:
            return display, kind, "ERR:" + repr(exc), None

    rows = []; failed = []
    with ThreadPoolExecutor(max_workers=3) as pool:
        for n, (display, kind, row, used) in enumerate(pool.map(work, uniq), 1):
            if isinstance(row, str):
                failed.append((display, row, kind)); print("ERR", display, row, file=sys.stderr)
            elif not row:
                failed.append((display, "NOT_FOUND", kind)); print("FAIL", display, kind, file=sys.stderr)
            else:
                rows.append(row)
            if n % 50 == 0:
                print(f"progress {n}/{len(uniq)} rows={len(rows)} failed={len(failed)}", file=sys.stderr)
    # dedupe ids again
    final=[]; ids=set()
    for r in rows:
        if r["id"] not in ids:
            ids.add(r["id"]); final.append(r)
    final.sort(key=lambda r: (r["countryCode"] != "CN", r["name"]))
    out = {"source": "Open-Meteo Geocoding snapshot (development-time build)", "count": len(final), "cities": final}
    with open("app/res/raw/cities.json", "w", encoding="utf-8") as f:
        json.dump(out, f, ensure_ascii=False, separators=(",", ":"))
    with open(CACHE_PATH, "w", encoding="utf-8") as cf:
        json.dump(_cache, cf, ensure_ascii=False)
    seeds = []
    for n in ["北京", "上海", "广州", "深圳", "成都"]:
        r = next((x for x in final if x["name"] == n), None)
        if r: seeds.append(r)
    json.dump(seeds, open("scripts/seed_cities.json", "w", encoding="utf-8"), ensure_ascii=False, indent=2)
    print(f"DONE cities={len(final)} failed={len(failed)}")
    print("FAILED:", failed)

if __name__ == "__main__":
    main()
