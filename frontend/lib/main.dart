import 'package:flutter/material.dart';
import 'package:shared_preferences/shared_preferences.dart';

import 'core/api_client.dart';
import 'core/auth_storage.dart';
import 'models/auth_session.dart';
import 'repositories/auth_repository.dart';
import 'screens/auth/auth_screen.dart';
import 'screens/home/portal_home.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  final preferences = await SharedPreferences.getInstance();
  const defaultBaseUrl = String.fromEnvironment(
    'CAREERPORTAL_API_URL',
    defaultValue: 'http://localhost:8080',
  );
  final baseUrl = preferences.getString('api_base_url') ?? defaultBaseUrl;
  final authStorage = AuthStorage();
  final api = ApiClient(authStorage: authStorage, baseUrl: baseUrl);
  final authRepository = AuthRepository(api, authStorage);
  runApp(
    CareerPortalApp(
      api: api,
      authRepository: authRepository,
      preferences: preferences,
    ),
  );
}

class CareerPortalApp extends StatefulWidget {
  const CareerPortalApp({
    required this.api,
    required this.authRepository,
    required this.preferences,
    super.key,
  });

  final ApiClient api;
  final AuthRepository authRepository;
  final SharedPreferences preferences;

  @override
  State<CareerPortalApp> createState() => _CareerPortalAppState();
}

class _CareerPortalAppState extends State<CareerPortalApp> {
  AuthSession? _session;
  Object? _restoreError;
  bool _loading = true;

  @override
  void initState() {
    super.initState();
    _restoreSession();
  }

  Future<void> _restoreSession() async {
    try {
      _session = await widget.authRepository.restoreSession();
    } catch (error) {
      _restoreError = error;
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  void _onAuthenticated(AuthSession session) {
    setState(() {
      _restoreError = null;
      _session = session;
    });
  }

  Future<void> _onLogout() async {
    try {
      await widget.authRepository.logout();
    } finally {
      if (mounted) setState(() => _session = null);
    }
  }

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'CareerPortal',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(
        colorScheme: ColorScheme.fromSeed(
          seedColor: const Color(0xFF087F5B),
          brightness: Brightness.light,
        ),
        useMaterial3: true,
        inputDecorationTheme: const InputDecorationTheme(
          border: OutlineInputBorder(),
        ),
        cardTheme: const CardThemeData(
          elevation: 1,
          margin: EdgeInsets.zero,
        ),
      ),
      home: _loading
          ? const Scaffold(body: Center(child: CircularProgressIndicator()))
          : _session == null
          ? AuthScreen(
              repository: widget.authRepository,
              initialError: _restoreError,
              onAuthenticated: _onAuthenticated,
            )
          : PortalHome(
              session: _session!,
              api: widget.api,
              preferences: widget.preferences,
              onLogout: _onLogout,
            ),
    );
  }
}
