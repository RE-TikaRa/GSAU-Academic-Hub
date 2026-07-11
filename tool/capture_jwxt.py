"""抓取甘农教务真实接口：起一个可见 Chromium，人工扫码登录后点一遍成绩/课表/考试，
把每条请求+响应实时写进 tool/capture/ 下的 JSONL，供解析层参考。"""

import json
import time
from pathlib import Path

from playwright.sync_api import sync_playwright

AUTH_URL = "https://authserver.gsau.edu.cn/authserver/login"
OUT_DIR = Path(__file__).parent / "capture"
OUT_DIR.mkdir(exist_ok=True)
LOG = OUT_DIR / f"traffic_{time.strftime('%Y%m%d_%H%M%S')}.jsonl"

# 只关心教务/认证域名的动态请求，静态资源（图片/字体/css）跳过
SKIP_EXT = (".png", ".jpg", ".jpeg", ".gif", ".svg", ".ico",
            ".woff", ".woff2", ".ttf", ".css", ".map")
WATCH_HOSTS = ("jwgl.gsau.edu.cn", "authserver.gsau.edu.cn")


def interesting(url: str) -> bool:
    if not any(h in url for h in WATCH_HOSTS):
        return False
    low = url.split("?")[0].lower()
    return not low.endswith(SKIP_EXT)


def main():
    fp = LOG.open("a", encoding="utf-8")
    count = 0

    def on_response(resp):
        nonlocal count
        url = resp.url
        if not interesting(url):
            return
        req = resp.request
        rec = {
            "ts": time.strftime("%H:%M:%S"),
            "method": req.method,
            "url": url,
            "status": resp.status,
            "req_headers": dict(req.headers),
            "post_data": req.post_data,
            "resp_headers": dict(resp.headers),
        }
        ctype = resp.headers.get("content-type", "")
        # 文本类响应留正文（json/html/xml），二进制跳过正文只留元信息
        if any(t in ctype for t in ("json", "html", "xml", "text", "javascript")):
            try:
                body = resp.text()
                rec["body"] = body[:20000]
            except Exception as e:  # noqa: BLE001
                rec["body_error"] = str(e)
        else:
            rec["body_skipped"] = ctype
        fp.write(json.dumps(rec, ensure_ascii=False) + "\n")
        fp.flush()
        count += 1
        print(f"[{count:>3}] {req.method} {resp.status} {url}")

    def bind(pg):
        pg.on("response", on_response)

    with sync_playwright() as p:
        # 用本机 Chrome 内核 + 关掉自动化特征，微信扫码回调不易被当机器人拦
        browser = p.chromium.launch(
            headless=False,
            channel="chrome",
            args=["--start-maximized",
                  "--disable-blink-features=AutomationControlled"],
        )
        ctx = browser.new_context(no_viewport=True)
        # context 级监听：登录后新开的标签/弹窗自动接管抓包
        ctx.on("page", bind)
        page = ctx.new_page()
        bind(page)
        page.goto(AUTH_URL)

        stop_flag = OUT_DIR / "STOP"
        if stop_flag.exists():
            stop_flag.unlink()
        print("=" * 70)
        print("浏览器已打开。请在窗口里完成：")
        print("  1) 扫码或短信登录统一认证")
        print("  2) 跳转进教务系统（会等 5 秒过人机检测）")
        print("  3) 依次点开：成绩查询 / 我的课表 / 考试安排")
        print(f"抓到的流量实时写入：{LOG}")
        print(f"结束时创建哨兵文件：{stop_flag}")
        print("=" * 70)
        # 后台运行没有终端，靠哨兵文件收尾：全部点完后创建 STOP 文件即退出
        while not stop_flag.exists():
            time.sleep(1)
        browser.close()

    print(f"\n共抓到 {count} 条接口请求，已存入 {LOG}")


if __name__ == "__main__":
    main()
