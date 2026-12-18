import 'package:dio/dio.dart';

import 'auth_storage.dart';

class ApiClient {
  ApiClient({required this.authStorage, required String baseUrl})
    : _dio = Dio(
        BaseOptions(
          baseUrl: _normalizeBaseUrl(baseUrl),
          connectTimeout: const Duration(seconds: 10),
          receiveTimeout: const Duration(seconds: 30),
          sendTimeout: const Duration(seconds: 30),
          headers: const {'Accept': 'application/json'},
        ),
      ) {
    _dio.interceptors.add(
      InterceptorsWrapper(
        onRequest: (options, handler) async {
          options.baseUrl = _dio.options.baseUrl;
          final token = await authStorage.readAccessToken();
          if (token != null && token.isNotEmpty) {
            options.headers['Authorization'] = 'Bearer $token';
          }
          handler.next(options);
        },
        onError: (error, handler) async {
          final request = error.requestOptions;
          if (error.response?.statusCode != 401 ||
              request.path.endsWith('/auth/refresh') ||
              request.extra['retriedAfterRefresh'] == true) {
            handler.next(error);
            return;
          }

          try {
            final refreshed = await _refreshSession();
            if (!refreshed) {
              handler.next(error);
              return;
            }
            request.extra['retriedAfterRefresh'] = true;
            request.headers['Authorization'] =
                'Bearer ${await authStorage.readAccessToken()}';
            handler.resolve(await _dio.fetch<dynamic>(request));
          } on DioException catch (refreshError) {
            handler.next(refreshError);
          } catch (refreshError) {
            handler.reject(
              DioException(
                requestOptions: request,
                error: refreshError,
                message: 'Unable to refresh the sign-in session.',
              ),
            );
          }
        },
      ),
    );
  }

  final AuthStorage authStorage;
  final Dio _dio;
  Future<bool>? _refreshing;

  String get baseUrl => _dio.options.baseUrl;

  void setBaseUrl(String value) {
    _dio.options.baseUrl = _normalizeBaseUrl(value);
  }

  Future<bool> _refreshSession() {
    return _refreshing ??= _performRefresh().whenComplete(() {
      _refreshing = null;
    });
  }

  Future<bool> _performRefresh() async {
    final refreshToken = await authStorage.readRefreshToken();
    if (refreshToken == null || refreshToken.isEmpty) return false;

    final refreshClient = Dio(
      BaseOptions(
        baseUrl: _dio.options.baseUrl,
        connectTimeout: _dio.options.connectTimeout,
        receiveTimeout: _dio.options.receiveTimeout,
        headers: const {'Accept': 'application/json'},
      ),
    );
    try {
      final response = await refreshClient.post<dynamic>(
        '/auth/refresh',
        data: {'refreshToken': refreshToken},
      );
      final data = response.data;
      if (data is! Map<String, dynamic> ||
          data['accessToken'] is! String ||
          data['refreshToken'] is! String) {
        await authStorage.clear();
        return false;
      }
      await authStorage.saveTokens(
        accessToken: data['accessToken'] as String,
        refreshToken: data['refreshToken'] as String,
      );
      return true;
    } on DioException {
      await authStorage.clear();
      return false;
    } finally {
      refreshClient.close();
    }
  }

  Future<dynamic> get(
    String path, {
    Map<String, dynamic>? queryParameters,
  }) async {
    final response = await _dio.get<dynamic>(
      path,
      queryParameters: queryParameters,
    );
    return response.data;
  }

  Future<dynamic> post(String path, {Object? data}) async {
    final response = await _dio.post<dynamic>(path, data: data);
    return response.data;
  }

  Future<dynamic> put(String path, {Object? data}) async {
    final response = await _dio.put<dynamic>(path, data: data);
    return response.data;
  }

  Future<dynamic> patch(String path, {Object? data}) async {
    final response = await _dio.patch<dynamic>(path, data: data);
    return response.data;
  }

  Future<dynamic> delete(String path) async {
    final response = await _dio.delete<dynamic>(path);
    return response.data;
  }

  Future<dynamic> upload(
    String path, {
    required String fileName,
    String? filePath,
    List<int>? bytes,
    void Function(int sent, int total)? onProgress,
  }) async {
    final file = filePath != null
        ? await MultipartFile.fromFile(filePath, filename: fileName)
        : bytes != null
        ? MultipartFile.fromBytes(bytes, filename: fileName)
        : null;
    if (file == null) {
      throw ArgumentError('A file path or file bytes are required.');
    }
    final response = await _dio.post<dynamic>(
      path,
      data: FormData.fromMap({'file': file}),
      options: Options(contentType: 'multipart/form-data'),
      onSendProgress: onProgress,
    );
    return response.data;
  }

  static String _normalizeBaseUrl(String url) =>
      url.trim().replaceAll(RegExp(r'/+$'), '');
}
