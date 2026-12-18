// This is a basic Flutter widget test.
//
// To perform an interaction with a widget in your test, use the WidgetTester
// utility in the flutter_test package. For example, you can send tap and scroll
// gestures. You can also use WidgetTester to find child widgets in the widget
// tree, read text, and verify that the values of widget properties are correct.

import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';

import 'package:frontend/core/api_client.dart';
import 'package:frontend/core/auth_storage.dart';
import 'package:frontend/repositories/auth_repository.dart';
import 'package:frontend/screens/auth/auth_screen.dart';

void main() {
  testWidgets('shows CareerPortal sign-in', (WidgetTester tester) async {
    final storage = AuthStorage();
    final api = ApiClient(
      authStorage: storage,
      baseUrl: 'http://localhost:8080',
    );
    final repository = AuthRepository(api, storage);

    await tester.pumpWidget(
      MaterialApp(
        home: AuthScreen(repository: repository, onAuthenticated: (_) {}),
      ),
    );

    expect(find.text('CareerPortal'), findsOneWidget);
    expect(find.text('Sign in'), findsOneWidget);
  });
}
