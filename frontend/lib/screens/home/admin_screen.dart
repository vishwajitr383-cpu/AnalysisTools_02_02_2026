import 'package:flutter/material.dart';

import '../../core/api_client.dart';
import '../../repositories/auth_repository.dart';

class AdminScreen extends StatefulWidget {
  const AdminScreen({
    required this.api,
    required this.currentUserId,
    super.key,
  });

  final ApiClient api;
  final String currentUserId;

  @override
  State<AdminScreen> createState() => _AdminScreenState();
}

class _AdminScreenState extends State<AdminScreen> {
  final _query = TextEditingController();
  Map<String, dynamic> _analytics = {};
  List<Map<String, dynamic>> _users = [];
  String? _error;
  bool _loading = true;

  @override
  void initState() {
    super.initState();
    _load();
  }

  @override
  void dispose() {
    _query.dispose();
    super.dispose();
  }

  Future<void> _load() async {
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      final result = await Future.wait([
        widget.api.get('/admin/analytics'),
        widget.api.get(
          '/admin/users',
          queryParameters: {
            if (_query.text.trim().isNotEmpty) 'query': _query.text.trim(),
          },
        ),
      ]);
      if (result[0] is! Map<String, dynamic> || result[1] is! List) {
        throw const FormatException('Unexpected admin response.');
      }
      _analytics = result[0] as Map<String, dynamic>;
      _users = (result[1] as List).whereType<Map<String, dynamic>>().toList();
    } catch (error) {
      _error = apiErrorMessage(error);
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _setEnabled(String id, bool enabled) async {
    try {
      await widget.api.patch(
        '/admin/users/$id/status',
        data: {'enabled': enabled},
      );
      await _load();
    } catch (error) {
      if (mounted) setState(() => _error = apiErrorMessage(error));
    }
  }

  Future<void> _setRole(String id, String role) async {
    try {
      await widget.api.patch('/admin/users/$id/role', data: {'role': role});
      await _load();
    } catch (error) {
      if (mounted) setState(() => _error = apiErrorMessage(error));
    }
  }

  Widget _metric(String label, String key) => Card(
    child: Padding(
      padding: const EdgeInsets.all(16),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(label),
          const SizedBox(height: 8),
          Text(
            _analytics[key]?.toString() ?? '0',
            style: Theme.of(context).textTheme.headlineSmall,
          ),
        ],
      ),
    ),
  );

  @override
  Widget build(BuildContext context) => Column(
    children: [
      Padding(
        padding: const EdgeInsets.all(20),
        child: Row(
          children: [
            Expanded(
              child: Text(
                'Platform administration',
                style: Theme.of(context).textTheme.headlineMedium,
              ),
            ),
            IconButton(
              tooltip: 'Refresh',
              onPressed: _load,
              icon: const Icon(Icons.refresh),
            ),
          ],
        ),
      ),
      if (_loading) const LinearProgressIndicator(),
      if (_error != null)
        ListTile(
          leading: const Icon(Icons.error_outline),
          title: Text(_error!),
        ),
      if (_analytics.isNotEmpty)
        Padding(
          padding: const EdgeInsets.symmetric(horizontal: 20),
          child: Wrap(
            spacing: 12,
            runSpacing: 12,
            children: [
              _metric('Users', 'totalUsers'),
              _metric('Published jobs', 'activeJobs'),
              _metric('Applications', 'applications'),
              _metric('Analyses', 'analyses'),
              _metric('Analysis-assisted', 'analysisAssistedApplications'),
            ],
          ),
        ),
      Padding(
        padding: const EdgeInsets.all(20),
        child: TextField(
          controller: _query,
          textInputAction: TextInputAction.search,
          onSubmitted: (_) => _load(),
          decoration: InputDecoration(
            labelText: 'Search users',
            prefixIcon: const Icon(Icons.search),
            suffixIcon: IconButton(
              tooltip: 'Search',
              onPressed: _load,
              icon: const Icon(Icons.arrow_forward),
            ),
          ),
        ),
      ),
      Expanded(
        child: ListView.builder(
          itemCount: _users.length,
          itemBuilder: (context, index) {
            final user = _users[index];
            final id = user['id']?.toString() ?? '';
            final isCurrentUser = id == widget.currentUserId;
            final enabled = user['enabled'] == true;
            return ListTile(
              title: Text(user['fullName']?.toString() ?? user['email'] ?? ''),
              subtitle: Text(
                '${user['email'] ?? ''} • ${user['role'] ?? ''}'
                '${user['verified'] == true ? ' • verified' : ''}',
              ),
              trailing: Wrap(
                crossAxisAlignment: WrapCrossAlignment.center,
                children: [
                  DropdownButton<String>(
                    value: user['role']?.toString() ?? 'CANDIDATE',
                    onChanged: isCurrentUser || id.isEmpty
                        ? null
                        : (value) {
                            if (value != null) _setRole(id, value);
                          },
                    items: const [
                      DropdownMenuItem(
                        value: 'CANDIDATE',
                        child: Text('Candidate'),
                      ),
                      DropdownMenuItem(
                        value: 'RECRUITER',
                        child: Text('Recruiter'),
                      ),
                      DropdownMenuItem(value: 'ADMIN', child: Text('Admin')),
                    ],
                  ),
                  Switch(
                    value: enabled,
                    onChanged: isCurrentUser || id.isEmpty
                        ? null
                        : (value) => _setEnabled(id, value),
                  ),
                ],
              ),
            );
          },
        ),
      ),
    ],
  );
}
