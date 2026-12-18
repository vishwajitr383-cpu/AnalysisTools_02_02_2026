import 'package:file_picker/file_picker.dart';
import 'package:flutter/material.dart';

import '../../core/api_client.dart';
import '../../core/api_endpoints.dart';
import '../../repositories/auth_repository.dart';

class ResumesScreen extends StatefulWidget {
  const ResumesScreen({required this.api, super.key});

  final ApiClient api;

  @override
  State<ResumesScreen> createState() => _ResumesScreenState();
}

class _ResumesScreenState extends State<ResumesScreen> {
  List<Map<String, dynamic>> _resumes = [];
  String? _error;
  bool _loading = false;
  double? _uploadProgress;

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
      final response = await widget.api.get(ApiEndpoints.resumes);
      final values = response is List
          ? response
          : response is Map<String, dynamic>
          ? response['items'] ?? response['resumes'] ?? response['data']
          : null;
      if (values is! List) {
        throw const FormatException('Unexpected resumes response.');
      }
      _resumes = values.whereType<Map<String, dynamic>>().toList();
    } catch (error) {
      _error = apiErrorMessage(error);
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _pickAndUpload() async {
    final result = await FilePicker.pickFiles(
      type: FileType.custom,
      allowedExtensions: const ['pdf', 'docx'],
      withData: true,
    );
    if (result == null || result.files.isEmpty) return;
    final file = result.files.first;
    if (file.size <= 0 || file.size > 5 * 1024 * 1024) {
      setState(() => _error = 'Choose a non-empty PDF or DOCX up to 5 MB.');
      return;
    }

    setState(() {
      _uploadProgress = 0;
      _error = null;
    });
    try {
      await widget.api.upload(
        ApiEndpoints.uploadResume,
        fileName: file.name,
        filePath: file.path,
        bytes: file.bytes,
        onProgress: (sent, total) {
          if (total > 0 && mounted) {
            setState(() => _uploadProgress = sent / total);
          }
        },
      );
      await _load();
    } catch (error) {
      if (mounted) setState(() => _error = apiErrorMessage(error));
    } finally {
      if (mounted) setState(() => _uploadProgress = null);
    }
  }

  Future<void> _delete(String id) async {
    try {
      await widget.api.delete(ApiEndpoints.resume(id));
      await _load();
    } catch (error) {
      if (mounted) setState(() => _error = apiErrorMessage(error));
    }
  }

  Future<void> _setDefault(String id) async {
    try {
      await widget.api.patch(ApiEndpoints.resumeDefault(id));
      await _load();
    } catch (error) {
      if (mounted) setState(() => _error = apiErrorMessage(error));
    }
  }

  Future<void> _analyze(String id) async {
    try {
      final result = await widget.api.post(
        ApiEndpoints.analyzeResume(id),
        data: const {},
      );
      if (result is! Map<String, dynamic>) {
        throw const FormatException('Unexpected resume analysis response.');
      }
      if (!mounted) return;
      await showDialog<void>(
        context: context,
        builder: (context) => AlertDialog(
          title: Text('ATS score: ${result['overallAtsScore'] ?? 0}%'),
          content: SizedBox(
            width: 520,
            child: ListView(
              shrinkWrap: true,
              children: [
                Text('Provider: ${result['provider'] ?? 'local'}'),
                const SizedBox(height: 12),
                _analysisList('Strengths', result['strengths']),
                _analysisList('Skill gaps', result['skillGaps']),
                _analysisList('Suggestions', result['suggestions']),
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

  Widget _analysisList(String title, dynamic values) {
    final items = values is List
        ? values.map((value) => value.toString()).toList()
        : <String>[];
    return ExpansionTile(
      tilePadding: EdgeInsets.zero,
      title: Text('$title (${items.length})'),
      children: [
        for (final item in items)
          ListTile(
            dense: true,
            leading: const Icon(Icons.check_circle_outline),
            title: Text(item),
          ),
      ],
    );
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
                'My resumes',
                style: Theme.of(context).textTheme.headlineMedium,
              ),
            ),
            FilledButton.icon(
              onPressed: _uploadProgress == null ? _pickAndUpload : null,
              icon: const Icon(Icons.upload_file),
              label: const Text('Upload PDF/DOCX'),
            ),
          ],
        ),
      ),
      if (_uploadProgress != null)
        LinearProgressIndicator(value: _uploadProgress),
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
        child: _resumes.isEmpty && !_loading
            ? const Center(
                child: Text('Your uploaded resumes will appear here.'),
              )
            : ListView.builder(
                itemCount: _resumes.length,
                itemBuilder: (context, index) {
                  final resume = _resumes[index];
                  final id = resume['id']?.toString() ?? '';
                  final bytes = (resume['fileSizeBytes'] as num?)?.toInt();
                  return ListTile(
                    leading: const Icon(Icons.picture_as_pdf_outlined),
                    title: Text(resume['fileName']?.toString() ?? 'Resume'),
                    subtitle: Text(
                      [
                        if (bytes != null) _formatBytes(bytes),
                        if (resume['uploadedAt'] != null)
                          resume['uploadedAt'].toString(),
                        if (resume['isDefault'] == true) 'Default resume',
                      ].join(' • '),
                    ),
                    trailing: Wrap(
                      spacing: 4,
                      children: [
                        IconButton(
                          tooltip: 'Analyze resume',
                          onPressed: id.isEmpty ? null : () => _analyze(id),
                          icon: const Icon(Icons.analytics_outlined),
                        ),
                        if (resume['isDefault'] != true)
                          IconButton(
                            tooltip: 'Set as default',
                            onPressed: id.isEmpty
                                ? null
                                : () => _setDefault(id),
                            icon: const Icon(Icons.star_outline),
                          ),
                        IconButton(
                          tooltip: 'Delete resume',
                          onPressed: id.isEmpty ? null : () => _delete(id),
                          icon: const Icon(Icons.delete_outline),
                        ),
                      ],
                    ),
                  );
                },
              ),
      ),
    ],
  );

  String _formatBytes(int bytes) {
    if (bytes < 1024 * 1024) return '${(bytes / 1024).ceil()} KB';
    return '${(bytes / (1024 * 1024)).toStringAsFixed(1)} MB';
  }
}
