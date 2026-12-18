import 'package:flutter/material.dart';

import '../../core/api_client.dart';
import '../../repositories/auth_repository.dart';

class NotificationsScreen extends StatefulWidget {
  const NotificationsScreen({required this.api, super.key});

  final ApiClient api;

  @override
  State<NotificationsScreen> createState() => _NotificationsScreenState();
}

class _NotificationsScreenState extends State<NotificationsScreen> {
  List<Map<String, dynamic>> _notifications = [];
  String? _error;
  bool _loading = true;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      final response = await widget.api.get('/notifications');
      if (response is! List) {
        throw const FormatException('Unexpected notifications response.');
      }
      _notifications = response.whereType<Map<String, dynamic>>().toList();
    } catch (error) {
      _error = apiErrorMessage(error);
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _markRead(String id) async {
    try {
      await widget.api.patch('/notifications/$id/read');
      await _load();
    } catch (error) {
      if (mounted) setState(() => _error = apiErrorMessage(error));
    }
  }

  Future<void> _clear() async {
    try {
      await widget.api.delete('/notifications');
      await _load();
    } catch (error) {
      if (mounted) setState(() => _error = apiErrorMessage(error));
    }
  }

  @override
  Widget build(BuildContext context) => Column(
    children: [
      Padding(
        padding: const EdgeInsets.all(20),
        child: Row(
          children: [
            Expanded(
              child: Text(
                'Notifications',
                style: Theme.of(context).textTheme.headlineMedium,
              ),
            ),
            TextButton(
              onPressed: _notifications.isEmpty ? null : _clear,
              child: const Text('Clear all'),
            ),
          ],
        ),
      ),
      if (_loading) const LinearProgressIndicator(),
      if (_error != null)
        ListTile(
          leading: const Icon(Icons.error_outline),
          title: Text(_error!),
          trailing: IconButton(
            tooltip: 'Retry',
            onPressed: _load,
            icon: const Icon(Icons.refresh),
          ),
        ),
      Expanded(
        child: _notifications.isEmpty && !_loading
            ? const Center(child: Text('You are all caught up.'))
            : ListView.builder(
                itemCount: _notifications.length,
                itemBuilder: (context, index) {
                  final notification = _notifications[index];
                  final id = notification['id']?.toString() ?? '';
                  final unread = notification['readAt'] == null;
                  return ListTile(
                    leading: Icon(
                      unread
                          ? Icons.notifications_active_outlined
                          : Icons.notifications_none_outlined,
                    ),
                    title: Text(notification['title']?.toString() ?? 'Update'),
                    subtitle: Text(notification['body']?.toString() ?? ''),
                    trailing: unread
                        ? IconButton(
                            tooltip: 'Mark as read',
                            onPressed: id.isEmpty ? null : () => _markRead(id),
                            icon: const Icon(Icons.done),
                          )
                        : null,
                  );
                },
              ),
      ),
    ],
  );
}
