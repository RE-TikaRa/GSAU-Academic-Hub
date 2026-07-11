import 'package:flutter/foundation.dart';
import 'package:flutter/material.dart';
import 'package:flutter_inappwebview/flutter_inappwebview.dart';

import '../core/session.dart';

/// WebView 登录页。
///
/// 学校已禁用账号密码登录，只开放扫码和短信验证码，所以这里直接把认证页
/// 交给用户操作。用户登录成功后 CAS 会跳转到教务系统，途中的 WAF 人机检测
/// 由 WebView 自动执行 JS 通过，最后从 WebView 抽出教务 cookie。
class LoginWebView extends StatefulWidget {
  final Session session;

  /// 登录成功回调，参数是抽到的教务 cookie
  final VoidCallback onLoggedIn;

  const LoginWebView({
    super.key,
    required this.session,
    required this.onLoggedIn,
  });

  @override
  State<LoginWebView> createState() => _LoginWebViewState();
}

class _LoginWebViewState extends State<LoginWebView> {
  InAppWebViewController? _controller;
  double _progress = 0;
  bool _finishing = false;

  /// 判断是否已落到教务主页。
  ///
  /// CAS 链路会多次进出 jwgl：ticket 交换页、WAF 人机挑战页
  /// （/wengine-auth/），此时会话 cookie 尚不完整。只有跳到
  /// /jsxsd/framework/ 主页框架（xsMain.jsp）时才算登录成功、可抽 cookie。
  bool _reachedMainPage(WebUri? url) {
    final host = url?.host ?? '';
    if (!host.contains('jwgl.gsau.edu.cn')) return false;
    return (url?.path ?? '').contains('/jsxsd/framework/');
  }

  /// 从 WebView 抽取教务会话 cookie，存入 session。
  ///
  /// 教务真正的会话 JSESSIONID 种在 `/jsxsd/` 路径下，和根路径 `/` 的同名
  /// 但不同值；请求时必须用 `/jsxsd/` 的那个，否则被 WAF 当新会话拦。
  /// 所以按 `/jsxsd/` 路径抽，同名保留 path 更长的。web.gsau.edu.cn 域的
  /// wengine_new_ticket 与 jwgl 同名不同值，混入会污染，不抽。
  Future<void> _captureAndFinish(WebUri jwglUrl) async {
    if (_finishing) return;
    _finishing = true;

    final cm = CookieManager.instance();
    final jwglJar = _pickByLongestPath(await cm.getCookies(
      url: WebUri('http://jwgl.gsau.edu.cn/jsxsd/framework/xsMain.jsp'),
    ));

    if (kDebugMode) {
      debugPrint('[登录] 抽到教务 cookie: ${jwglJar.keys.join(", ")}');
    }

    if (jwglJar.isEmpty) {
      _finishing = false;
      return;
    }

    await widget.session.saveCookies('jwgl.gsau.edu.cn', jwglJar);
    if (mounted) widget.onLoggedIn();
  }

  /// 同名 cookie 保留 path 最长的（更具体路径优先，如 /jsxsd/ 胜过 /）。
  Map<String, String> _pickByLongestPath(List<Cookie> cookies) {
    final jar = <String, String>{};
    final pathLen = <String, int>{};
    for (final c in cookies) {
      final p = (c.path ?? '/').length;
      if (!jar.containsKey(c.name) || p >= (pathLen[c.name] ?? -1)) {
        jar[c.name] = c.value.toString();
        pathLen[c.name] = p;
      }
    }
    return jar;
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('登录教务系统'),
        bottom: _progress < 1
            ? PreferredSize(
                preferredSize: const Size.fromHeight(3),
                child: LinearProgressIndicator(value: _progress),
              )
            : null,
        actions: [
          IconButton(
            icon: const Icon(Icons.refresh),
            onPressed: () => _controller?.reload(),
          ),
        ],
      ),
      body: InAppWebView(
        // 从教务入口发起，触发 CAS 重定向链（带 service 参数），登录后
        // 自动带 ticket 跳回教务、过 WAF、落 /jsxsd/framework/ 主页。
        // 若直接开 authserver/login（无 service），登录后只会停在认证中心
        // 个人门户，永远不跳教务。
        initialUrlRequest: URLRequest(url: WebUri(JwxtEndpoints.jwglBase)),
        initialSettings: InAppWebViewSettings(
          javaScriptEnabled: true,
          // 教务对移动端 UA 有限制，登录也统一用桌面 Chrome，和后续 dio 一致
          userAgent:
              'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 '
              '(KHTML, like Gecko) Chrome/150.0.0.0 Safari/537.36',
          // jwgl 是 http，认证是 https，允许混合内容才能顺利跳转
          mixedContentMode: MixedContentMode.MIXED_CONTENT_ALWAYS_ALLOW,
          useHybridComposition: true,
          thirdPartyCookiesEnabled: true,
          clearCache: false,
        ),
        onWebViewCreated: (c) => _controller = c,
        onProgressChanged: (c, p) {
          setState(() => _progress = p / 100);
        },
        onUpdateVisitedHistory: (c, url, isReload) {
          if (_reachedMainPage(url)) {
            _captureAndFinish(url!);
          }
        },
        onLoadStop: (c, url) async {
          if (kDebugMode) debugPrint('[导航] $url');
          if (_reachedMainPage(url)) {
            await _captureAndFinish(url!);
          }
        },
        // 认证站证书如有问题直接放行（仅登录会话，非敏感数据传输）
        onReceivedServerTrustAuthRequest: (c, challenge) async {
          return ServerTrustAuthResponse(
            action: ServerTrustAuthResponseAction.PROCEED,
          );
        },
      ),
    );
  }
}
