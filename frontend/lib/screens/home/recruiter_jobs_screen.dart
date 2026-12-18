import 'package:flutter/material.dart';

import '../../core/api_client.dart';
import '../../repositories/auth_repository.dart';

class RecruiterJobsScreen extends StatefulWidget {
  const RecruiterJobsScreen({required this.api, super.key});

  final ApiClient api;

  @override
  State<RecruiterJobsScreen> createState() => _RecruiterJobsScreenState();
}

class _RecruiterJobsScreenState extends State<RecruiterJobsScreen> {
  List<Map<String, dynamic>> _jobs = [];
  bool _loading = true;
  String? _error;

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
      final response = await widget.api.get('/jobs/managed');
      if (response is! List) {
        throw const FormatException('Unexpected managed jobs response.');
      }
      _jobs = response.whereType<Map<String, dynamic>>().toList();
    } catch (error) {
      _error = apiErrorMessage(error);
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _createJob() async {
    final title = TextEditingController();
    final company = TextEditingController();
    final location = TextEditingController();
    final description = TextEditingController();
    final formKey = GlobalKey<FormState>();
    final request = await showDialog<Map<String, dynamic>>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Create a job listing'),
        content: SizedBox(
          width: 480,
          child: Form(
            key: formKey,
            child: SingleChildScrollView(
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  _requiredField(title, 'Job title'),
                  const SizedBox(height: 12),
                  _requiredField(company, 'Company'),
                  const SizedBox(height: 12),
                  _requiredField(location, 'Location'),
                  const SizedBox(height: 12),
                  _requiredField(description, 'Description', maxLines: 5),
                ],
              ),
            ),
          ),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context),
            child: const Text('Cancel'),
          ),
          FilledButton(
            onPressed: () {
              if (!formKey.currentState!.validate()) return;
              Navigator.pop(context, {
                'title': title.text.trim(),
                'companyName': company.text.trim(),
                'location': location.text.trim(),
                'description': description.text.trim(),
                'workMode': 'REMOTE',
                'employmentType': 'FULL_TIME',
                'requiredSkills': <String>[],
                'publish': false,
              });
            },
            child: const Text('Save draft'),
          ),
        ],
      ),
    );
    title.dispose();
    company.dispose();
    location.dispose();
    description.dispose();
    if (request == null) return;
    try {
      await widget.api.post('/jobs', data: request);
      await _load();
    } catch (error) {
      if (mounted) {
        setState(() => _error = apiErrorMessage(error));
      }
    }
  }

  Future<void> _changeStatus(String id, String status) async {
    try {
      await widget.api.patch('/jobs/$id/status', data: {'status': status});
      await _load();
    } catch (error) {
      if (mounted) setState(() => _error = apiErrorMessage(error));
    }
  }

  Future<void> _showApplicants(String id) async {
    try {
      final response = await widget.api.get('/jobs/$id/applications');
      if (response is! List) {
        throw const FormatException('Unexpected applicants response.');
      }
      if (!mounted) return;
      await showDialog<void>(
        context: context,
        builder: (context) => AlertDialog(
          title: const Text('Applicants'),
          content: SizedBox(
            width: 520,
            child: response.isEmpty
                ? const Text('No applications yet.')
                : ListView(
                    shrinkWrap: true,
                    children: [
                      for (final item
                          in response.whereType<Map<String, dynamic>>())
                        ListTile(
                          title: Text(
                            item['candidateName']?.toString() ??
                                item['userName']?.toString() ??
                                'Candidate application',
                          ),
                          subtitle: Text(
                            'Status: ${item['status'] ?? 'APPLIED'}',
                          ),
                          trailing: PopupMenuButton<String>(
                            enabled:
                                item['status'] != 'REJECTED' &&
                                item['status'] != 'HIRED' &&
                                item['status'] != 'WITHDRAWN',
                            tooltip: 'Update status',
                            onSelected: (status) => _updateApplication(
                              item['id'].toString(),
                              status,
                            ),
                            itemBuilder: (context) {
                              final status = item['status']?.toString();
                              if (status == 'APPLIED') {
                                return const [
                                  PopupMenuItem(
                                    value: 'UNDER_REVIEW',
                                    child: Text('Under review'),
                                  ),
                                  PopupMenuItem(
                                    value: 'REJECTED',
                                    child: Text('Reject'),
                                  ),
                                ];
                              }
                              if (status == 'UNDER_REVIEW') {
                                return const [
                                  PopupMenuItem(
                                    value: 'SHORTLISTED',
                                    child: Text('Shortlist'),
                                  ),
                                  PopupMenuItem(
                                    value: 'REJECTED',
                                    child: Text('Reject'),
                                  ),
                                ];
                              }
                              return const [
                                PopupMenuItem(
                                  value: 'HIRED',
                                  child: Text('Mark hired'),
                                ),
                                PopupMenuItem(
                                  value: 'REJECTED',
                                  child: Text('Reject'),
                                ),
                              ];
                            },
                          ),
                        ),
                    ],
                  ),
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(context),
              child: const Text('Close'),
            ),
          ],
        ),
      );
    } catch (error) {
      if (mounted) setState(() => _error = apiErrorMessage(error));
    }
  }

  Future<void> _updateApplication(String id, String status) async {
    try {
      await widget.api.patch(
        '/applications/$id/status',
        data: {'status': status},
      );
      await _load();
    } catch (error) {
      if (mounted) setState(() => _error = apiErrorMessage(error));
    }
  }

  Widget _requiredField(
    TextEditingController controller,
    String label, {
    int maxLines = 1,
  }) => TextFormField(
    controller: controller,
    maxLines: maxLines,
    decoration: InputDecoration(labelText: label),
    validator: (value) =>
        value == null || value.trim().isEmpty ? '$label is required' : null,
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
                'Manage job listings',
                style: Theme.of(context).textTheme.headlineMedium,
              ),
            ),
            FilledButton.icon(
              onPressed: _createJob,
              icon: const Icon(Icons.add),
              label: const Text('Create job'),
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
        child: ListView.separated(
          padding: const EdgeInsets.all(20),
          itemCount: _jobs.length,
          separatorBuilder: (_, _) => const SizedBox(height: 10),
          itemBuilder: (context, index) {
            final job = _jobs[index];
            final id = job['id']?.toString() ?? '';
            final status = job['status']?.toString() ?? 'DRAFT';
            return Card(
              child: ListTile(
                title: Text(job['title']?.toString() ?? 'Untitled job'),
                subtitle: Text(
                  '${job['companyName'] ?? ''} • ${job['location'] ?? ''} • $status',
                ),
                trailing: PopupMenuButton<String>(
                  onSelected: (action) {
                    if (action == 'applicants') {
                      _showApplicants(id);
                    } else {
                      _changeStatus(id, action);
                    }
                  },
                  itemBuilder: (context) => [
                    const PopupMenuItem(
                      value: 'applicants',
                      child: Text('View applicants'),
                    ),
                    if (status == 'DRAFT' || status == 'PAUSED')
                      const PopupMenuItem(
                        value: 'PUBLISHED',
                        child: Text('Publish'),
                      ),
                    if (status == 'PUBLISHED')
                      const PopupMenuItem(
                        value: 'PAUSED',
                        child: Text('Pause'),
                      ),
                    if (status != 'CLOSED')
                      const PopupMenuItem(
                        value: 'CLOSED',
                        child: Text('Close'),
                      ),
                  ],
                ),
              ),
            );
          },
        ),
      ),
    ],
  );
}
