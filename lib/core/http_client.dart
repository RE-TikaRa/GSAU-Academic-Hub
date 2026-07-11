import 'package:dio/dio.dart';

import 'session.dart';

/// 带教务会话 cookie 的 HTTP 客户端。
///
/// 登录由 WebView 完成，cookie 存在 [Session] 里。这里每次请求自动带上
/// jwgl 域名的 cookie，直接调教务内部接口，比走 WebView 快。
class JwxtHttpClient {
  final Session session;
  final Dio _dio;

  JwxtHttpClient(this.session)
      : _dio = Dio(BaseOptions(
          baseUrl: JwxtEndpoints.jwglBase,
          connectTimeout: const Duration(seconds: 15),
          receiveTimeout: const Duration(seconds: 15),
          // 教务返回 UTF-8 页面，用字节接收后由 api 层解码
          responseType: ResponseType.bytes,
          headers: {
            // 教务对移动端 UA 有限制，统一用桌面 Chrome（与抓包验证成功的一致）
            'User-Agent':
                'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 '
                    '(KHTML, like Gecko) Chrome/150.0.0.0 Safari/537.36',
          },
          validateStatus: (s) => s != null && s < 500,
        )) {
    _dio.interceptors.add(InterceptorsWrapper(
      onRequest: (options, handler) {
        // 只发 jwgl 域 cookie。web.gsau.edu.cn 域的 wengine_new_ticket 与
        // jwgl 域同名不同值，混进来会覆盖掉 jwgl 的正确 ticket，被 WAF 拦。
        final cookie = session.cookieHeaderFor(const ['jwgl.gsau.edu.cn']);
        if (cookie.isNotEmpty) {
          options.headers['Cookie'] = cookie;
        }
        handler.next(options);
      },
    ));
  }

  Future<Response<List<int>>> get(String path,
      {Map<String, dynamic>? query, Map<String, dynamic>? headers}) {
    return _dio.get<List<int>>(path,
        queryParameters: query, options: Options(headers: headers));
  }

  Future<Response<List<int>>> post(String path,
      {Object? data, Map<String, dynamic>? query, Map<String, dynamic>? headers}) {
    return _dio.post<List<int>>(path,
        data: data, queryParameters: query, options: Options(headers: headers));
  }
}
