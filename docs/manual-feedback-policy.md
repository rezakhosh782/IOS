# Feedback only allows manual upload

2026-10-29, unpublished/undeployed candidates.

- iOS and Android only keep the ”Upload Feedback Now” button on the settings/debug pages. There is no automatic feedback upload entry after timing, startup, exception, end of call, SMS send/receive.
- Both end uploaders accept only precise ones before reading logs, requesting Android snapshots, or entering the upload queue `trigger=manual`; other values are rejected directly and cannot be re-enabled by old calls for automatic uploads.
- Relay `/v1/feedback` To the non `manual`Request return (with missing trigger) `403 manual_feedback_required`No attachments are uploaded, no Notion pages are created. This worker is deployed only for online requests.
- `trigger` It is the product policy field, not an authentication mechanism, and it does not prove that the user actually clicked. the client must still only call the uploader from the manual button.
- Local logs, manual export/share, call signaling, APNs sync with SMS business are not part of the feedback auto-upload and are not affected by this change.
- No existing Notion feedback is cleared, no auto-repeal history feedback or new background retry tasks.

Upgrade Boundaries: Source code changes are not equal to older versions on your phone; client needs to build installation, server needs to be deployed independently.

Return to iOS `ManualFeedbackPolicyTests`; Android `FeedbackUploadPolicyTests`; Relay `feedback-policy.test.mjs`(Simulate Notion, verify automatic trigger of zero external requests, manual trigger of normal).
