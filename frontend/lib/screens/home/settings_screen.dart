import 'package:flutter/material.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../../core/api_client.dart';
import '../../core/api_endpoints.dart';
import '../../repositories/auth_repository.dart';

class SettingsScreen extends StatefulWidget {
  const SettingsScreen({
    required this.api,
    required this.preferences,
    required this.onLogout,
    super.key,
  });

  final ApiClient api;
  final SharedPreferences preferences;
  final Future<void> Function() onLogout;

  @override
  State<SettingsScreen> createState() => _SettingsScreenState();
}

class _SettingsScreenState extends State<SettingsScreen> {
  late final TextEditingController _url;
  bool _checking = false;
  String? _status;
  bool _connected = false;

  @override
  void initState() {
    super.initState();
    _url = TextEditingController(text: widget.api.baseUrl);
  }

  @override
  void dispose() {
    _url.dispose();
    super.dispose();
  }

  Future<void> _saveUrl() async {
    final value = _url.text.trim();
    final uri = Uri.tryParse(value);
    if (uri == null ||
        !uri.hasScheme ||
        uri.host.isEmpty ||
        !{'http', 'https'}.contains(uri.scheme)) {
      setState(() => _status = 'Enter a valid http or https API base URL.');
      return;
    }
    widget.api.setBaseUrl(value);
    await widget.preferences.setString('api_base_url', widget.api.baseUrl);
    if (mounted) {
      setState(() => _status = 'API URL saved.');
      ScaffoldMessenger.of(context)
          .showSnackBar(const SnackBar(content: Text('API endpoint saved.')));
    }
  }

  Future<void> _testConnection() async {
    await _saveUrl();
    if (!mounted || _status == 'Enter a valid http or https API base URL.') {
      return;
    }
    setState(() {
      _checking = true;
      _status = null;
    });
    try {
      final result = await widget.api.get(ApiEndpoints.health);
      if (mounted) {
        setState(() {
          _connected = true;
          _status = 'Connected: $result';
        });
      }
    } catch (error) {
      if (mounted) {
        setState(() {
          _connected = false;
          _status = apiErrorMessage(error);
        });
      }
    } finally {
      if (mounted) setState(() => _checking = false);
    }
  }

  Future<void> _logout() async {
    try {
      await widget.onLogout();
    } catch (error) {
      if (mounted) {
        ScaffoldMessenger.of(context)
            .showSnackBar(SnackBar(content: Text(apiErrorMessage(error))));
      }
    }
  }

  @override
  Widget build(BuildContext context) => ListView(
    padding: const EdgeInsets.all(24),
    children: [
      Text('Settings', style: Theme.of(context).textTheme.headlineMedium),
      const SizedBox(height: 16),
      Card(
        child: Padding(
          padding: const EdgeInsets.all(20),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Text(
                'Backend API',
                style: Theme.of(context).textTheme.titleLarge,
              ),
              const SizedBox(height: 12),
              TextField(
                controller: _url,
                keyboardType: TextInputType.url,
                decoration: const InputDecoration(labelText: 'API base URL'),
              ),
              const SizedBox(height: 12),
              Wrap(
                spacing: 8,
                children: [
                  OutlinedButton(
                    onPressed: _saveUrl,
                    child: const Text('Save URL'),
                  ),
                  FilledButton(
                    onPressed: _checking ? null : _testConnection,
                    child: Text(_checking ? 'Checking…' : 'Test connection'),
                  ),
                ],
              ),
              if (_status != null) ...[
                const SizedBox(height: 12),
                Text(
                  _status!,
                  style: TextStyle(
                    color: _connected
                        ? Theme.of(context).colorScheme.primary
                        : Theme.of(context).colorScheme.error,
                  ),
                ),
              ],
            ],
          ),
        ),
      ),
      const SizedBox(height: 16),
      Card(
        child: ListTile(
          leading: const Icon(Icons.lock_outline),
          title: const Text('Account session'),
          subtitle: const Text(
            'Access and refresh tokens are stored securely on this device.',
          ),
          trailing: TextButton(
            onPressed: _logout,
            child: const Text('Sign out'),
          ),
        ),
      ),
    ],
  );
}
