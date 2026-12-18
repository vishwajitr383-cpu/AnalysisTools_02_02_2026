import 'package:flutter/material.dart';

import '../../core/api_client.dart';
import '../../core/api_endpoints.dart';
import '../../models/auth_session.dart';
import '../../repositories/auth_repository.dart';

class DashboardScreen extends StatefulWidget {
  const DashboardScreen({required this.api, required this.session, super.key});

  final ApiClient api;
  final AuthSession session;

  @override
  State<DashboardScreen> createState() => _DashboardScreenState();
}

class _DashboardScreenState extends State<DashboardScreen> {
  late Future<dynamic> _health;
  late Future<dynamic> _stats;

  @override
  void initState() {
    super.initState();
    _health = widget.api.get(ApiEndpoints.health);
    _stats = widget.api.get(ApiEndpoints.dashboardStats);
  }

  @override
  Widget build(BuildContext context) {
    return ListView(
      padding: const EdgeInsets.all(24),
      children: [
        Text(
          'Welcome, ${widget.session.fullName}',
          style: Theme.of(context).textTheme.headlineMedium,
        ),
        const SizedBox(height: 8),
        Text('Role: ${widget.session.role}'),
        const SizedBox(height: 24),
        Card(
          child: ListTile(
            leading: const Icon(Icons.cloud_done_outlined),
            title: const Text('CareerPortal API'),
            subtitle: FutureBuilder<dynamic>(
              future: _health,
              builder: (context, snapshot) {
                if (snapshot.connectionState == ConnectionState.waiting) {
                  return const Text('Checking API connection…');
                }
                if (snapshot.hasError) {
                  return Text(apiErrorMessage(snapshot.error!));
                }
                return Text('Connected: ${snapshot.data}');
              },
            ),
            trailing: IconButton(
              tooltip: 'Retry connection',
              onPressed: () =>
                  setState(() => _health = widget.api.get(ApiEndpoints.health)),
              icon: const Icon(Icons.refresh),
            ),
          ),
        ),
        const SizedBox(height: 16),
        FutureBuilder<dynamic>(
          future: _stats,
          builder: (context, snapshot) {
            if (snapshot.connectionState == ConnectionState.waiting) {
              return const LinearProgressIndicator();
            }
            if (snapshot.hasError) {
              return Card(
                child: ListTile(
                  title: Text(apiErrorMessage(snapshot.error!)),
                  trailing: IconButton(
                    tooltip: 'Retry dashboard',
                    onPressed: () => setState(
                      () =>
                          _stats = widget.api.get(ApiEndpoints.dashboardStats),
                    ),
                    icon: const Icon(Icons.refresh),
                  ),
                ),
              );
            }
            final data = snapshot.data;
            if (data is! Map<String, dynamic>) {
              return const Text('Dashboard metrics are unavailable.');
            }
            return Wrap(
              spacing: 12,
              runSpacing: 12,
              children: [
                _metric('Applications', data['applicationsSent']),
                _metric('Shortlisted', data['shortlistedCount']),
                _metric('Saved jobs', data['savedJobs']),
                _metric('Resumes', data['resumes']),
                _metric('Analyses', data['analysisCount']),
                _metric('Latest ATS score', data['latestAtsScore']),
              ],
            );
          },
        ),
      ],
    );
  }

  Widget _metric(String label, dynamic value) => SizedBox(
    width: 180,
    child: Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(label),
            const SizedBox(height: 8),
            Text(
              value?.toString() ?? '0',
              style: Theme.of(context).textTheme.headlineSmall,
            ),
          ],
        ),
      ),
    ),
  );
}
