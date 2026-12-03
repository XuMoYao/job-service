#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
用法: python leetcode_recent_ac.py <userSlug>
成功: 将接口返回的 JSON 打印到 stdout, 退出码 0
失败: 错误信息打印到 stderr, 退出码非 0
只使用标准库, 无需 pip install
"""
import json
import sys
import urllib.request
import urllib.error

URL = "https://leetcode.cn/graphql/noj-go/"

QUERY = """
    query recentAcSubmissions($userSlug: String!) {
  recentACSubmissions(userSlug: $userSlug) {
    submissionId
    submitTime
    question {
      title
      translatedTitle
      titleSlug
      questionFrontendId
    }
  }
}
    """


def fetch_recent_ac(user_slug: str) -> dict:
    payload = {
        "query": QUERY,
        "variables": {"userSlug": user_slug},
        "operationName": "recentAcSubmissions",
    }
    req = urllib.request.Request(
        URL,
        data=json.dumps(payload).encode("utf-8"),
        headers={
            "Content-Type": "application/json",
            "Referer": "https://leetcode.cn/",
            "User-Agent": "Mozilla/5.0",
        },
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=15) as resp:
        return json.loads(resp.read().decode("utf-8"))


def main() -> int:
    if len(sys.argv) != 2 or not sys.argv[1].strip():
        print("usage: leetcode_recent_ac.py <userSlug>", file=sys.stderr)
        return 2

    try:
        result = fetch_recent_ac(sys.argv[1].strip())
    except urllib.error.HTTPError as e:
        print(f"HTTP error: {e.code} {e.reason}", file=sys.stderr)
        return 1
    except Exception as e:
        print(f"request failed: {e}", file=sys.stderr)
        return 1

    # 强制 UTF-8 输出, 避免 Windows 下中文乱码
    sys.stdout.reconfigure(encoding="utf-8")
    print(json.dumps(result, ensure_ascii=False))
    return 0


if __name__ == "__main__":
    sys.exit(main())
