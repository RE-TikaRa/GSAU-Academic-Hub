import 'dart:convert';
import 'package:flutter/foundation.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';

/// 教务系统的会话地址常量。
///
/// 登录从教务入口发起，CAS 重定向链会自动带出认证/WAF 地址，无需硬编码。
class JwxtEndpoints {
  static const jwglBase = 'http://jwgl.gsau.edu.cn';
}

/// 登录会话：持有教务系统的 cookie，负责持久化与恢复。
///
/// 登录走 WebView（扫码/短信），成功后从 WebView 抽出 cookie 交给这里保存。
/// 之后原生 HTTP 请求带上这些 cookie 直接调教务接口。
class Session extends ChangeNotifier {
  static const _storage = FlutterSecureStorage();
  static const _cookieKey = 'jwxt_cookies';

  /// 域名 -> (cookie 名 -> cookie 值)
  final Map<String, Map<String, String>> _cookies = {};

  bool get isLoggedIn => _cookies.isNotEmpty;

  /// 用 WebView 抽出的 cookie 覆盖当前会话
  Future<void> saveCookies(String domain, Map<String, String> cookies) async {
    if (cookies.isEmpty) return;
    _cookies[domain] = cookies;
    await _persist();
    notifyListeners();
  }

  /// 拼成 HTTP 请求头用的 Cookie 字符串，合并多个域。
  ///
  /// 教务请求要同时带 jwgl 的会话 cookie 和 web.gsau.edu.cn 域的 WAF 票据
  /// （wengine_new_ticket），少一个都会被 WAF/服务端当未登录。
  String cookieHeaderFor(List<String> domains) {
    final merged = <String, String>{};
    for (final d in domains) {
      final jar = _cookies[d];
      if (jar != null) merged.addAll(jar);
    }
    if (merged.isEmpty) return '';
    return merged.entries.map((e) => '${e.key}=${e.value}').join('; ');
  }

  Future<void> clear() async {
    _cookies.clear();
    await _storage.delete(key: _cookieKey);
    notifyListeners();
  }

  Future<void> restore() async {
    final raw = await _storage.read(key: _cookieKey);
    if (raw == null) return;
    final decoded = jsonDecode(raw) as Map<String, dynamic>;
    _cookies.clear();
    decoded.forEach((domain, jar) {
      _cookies[domain] = Map<String, String>.from(jar as Map);
    });
    notifyListeners();
  }

  Future<void> _persist() async {
    await _storage.write(key: _cookieKey, value: jsonEncode(_cookies));
  }
}
