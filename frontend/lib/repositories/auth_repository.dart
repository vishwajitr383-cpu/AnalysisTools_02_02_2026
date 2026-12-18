import 'package:dio/dio.dart';

import '../core/api_client.dart';
import '../core/api_endpoints.dart';
import '../core/auth_storage.dart';
import '../models/auth_session.dart';

class AuthRepository {
  AuthRepository(this._api, this._storage);

  final ApiClient _api;
  final AuthStorage _storage;

  Future<AuthSession> register({
    required String fullName,
    required String email,
    required String password,
    String? phone,
    bool recruiter = false,
  }) async {
    final response = await _api.post(
      recruiter ? ApiEndpoints.registerRecruiter : ApiEndpoints.register,
      data: {
        'fullName': fullName,
        'email': email,
        'password': password,
        if (phone != null && phone.trim().isNotEmpty) 'phone': phone.trim(),
      },
    );
    return _saveSession(response);
  }

  Future<AuthSession> login({
    required String email,
    required String password,
  }) async {
    final response = await _api.post(
      ApiEndpoints.login,
      data: {'email': email, 'password': password},
    );
    return _saveSession(response);
  }

  Future<AuthSession?> restoreSession() async {
    final token = await _storage.readAccessToken();
    if (token == null || token.isEmpty) return null;
    try {
      final response = await _api.get(ApiEndpoints.currentUser);
      if (response is! Map<String, dynamic>) {
        throw const FormatException('Unexpected current-user response.');
      }
      return AuthSession.fromJson(response);
    } on DioException catch (error) {
      if (error.response?.statusCode == 401) {
        await _storage.clear();
        return null;
      }
      rethrow;
    }
  }

  Future<void> logout() async {
    final refreshToken = await _storage.readRefreshToken();
    try {
      if (refreshToken != null) {
        await _api.post(
          ApiEndpoints.logout,
          data: {'refreshToken': refreshToken},
        );
      }
    } finally {
      await _storage.clear();
    }
  }

  Future<AuthSession> _saveSession(dynamic response) async {
    if (response is! Map<String, dynamic> ||
        response['accessToken'] is! String ||
        response['refreshToken'] is! String) {
      throw const FormatException('Unexpected authentication response.');
    }
    final user = response['user'];
    final userData = user is Map<String, dynamic> ? user : response;
    await _storage.saveTokens(
      accessToken: response['accessToken'] as String,
      refreshToken: response['refreshToken'] as String,
    );
    return AuthSession.fromJson(userData);
  }
}

String apiErrorMessage(Object error) {
  if (error is DioException) {
    final data = error.response?.data;
    if (data is Map<String, dynamic>) {
      final message = data['message'] ?? data['error'] ?? data['detail'];
      if (message != null) return message.toString();
    }
    if (error.response?.statusCode == 401) {
      return 'Your session expired. Please sign in again.';
    }
    if (error.type == DioExceptionType.connectionError ||
        error.type == DioExceptionType.connectionTimeout) {
      return 'Cannot connect to the API at ${error.requestOptions.baseUrl}. Check the server and API URL.';
    }
    return error.message ?? 'The API request failed.';
  }
  return error.toString();
}
