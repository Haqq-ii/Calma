# PAB implementation map — v1.2

Status planned; every checkbox pending until actual code/build/test. Source worksheet PAB EN and ID in sources/. Proposed package com.fantasticefive.calma.

[Penelusuran bukti 5.0](reports/PHASE_05_0_REPORT.md) dan [hasil stabilisasi](reports/PHASE_05_0D_REPORT.md) melengkapi daftar rencana. Explore memakai Route.Education. Room dan DataStore masih belum diimplementasikan. Pertahankan semua kotak belum diterima sampai review worksheet.

## Coverage

| # | Topic (English / Indonesia) | Planned class/file/function | Verified |
|---|---|---|---|
| 1 | Kotlin essentials: variables, control flow, functions<br>Dasar Kotlin: variabel, kontrol alur, fungsi | MoodScale.kt: normalizeMood(); ScreeningScorer.kt: score() | ☐ |
| 2 | OOP: class, inheritance, abstract class, interface, visibility, overriding, null safety<br>OOP: kelas, pewarisan, kelas abstrak, antarmuka, visibilitas, overriding, null safety | CheckInRepository.kt; RemoteCheckInRepository.kt; FakeCheckInRepository.kt; BaseCalmaViewModel.kt; DailyCheckInViewModel.kt | ☐ |
| 3 | Data class, enum, companion object, extension function, collections<br>Data class, enum, companion object, extension function, koleksi | DailyEntry.kt; MoodLevel.kt; InstrumentCode.kt; DateExtensions.kt: toLocalDate(); DailyEntry.Companion | ☐ |
| 4 | Lambda, higher-order functions, map/filter/sortedBy, scope functions<br>Lambda, higher-order function, map/filter/sortedBy, scope function | DailyTrendsUseCase.kt: transform(); DiaryScreen.kt: onClick lambda; map/filter/sortedBy/let | ☐ |
| 5 | Compose basics: @Composable, Modifier, Button, TextField, event handler<br>Dasar Compose: @Composable, Modifier, Button, TextField, event handler | DailyCheckInScreen.kt; DiaryEditScreen.kt: onSave; ProfileEditScreen.kt | ☐ |
| 6 | Layout: Column, Row, Box, Scaffold, Material 3<br>Layout: Column, Row, Box, Scaffold, Material 3 | StudentScaffold.kt; HomeScreen.kt; CalmaButton.kt | ☐ |
| 7 | State: remember, rememberSaveable, mutableStateOf, recomposition, state hoisting<br>State: remember, rememberSaveable, mutableStateOf, recomposition, state hoisting | MoodPicker.kt: selectedMood/onMoodChange; DailyCheckInScreen.kt; AvatarSourceScreen.kt | ☐ |
| 8 | LazyColumn / LazyRow / LazyVerticalGrid, Card, Material 3 theme<br>LazyColumn / LazyRow / LazyVerticalGrid, Card, tema Material 3 | HistoryScreen.kt; EducationScreen.kt; CommunityScreen.kt; CalmaTheme.kt | ☐ |
| 9 | UI/UX: hierarchy, consistency, accessibility, adaptive layout<br>UI/UX: hierarki, konsistensi, aksesibilitas, layout adaptif | CalmaTheme.kt; AdaptiveHomeScreen.kt; CalmaButton.kt: semantics, min 48dp; AdaptiveCareLayout.kt | ☐ |
| 10 | MVVM: separation of concerns, ViewModel, lifecycle<br>MVVM: pemisahan tanggung jawab, ViewModel, lifecycle | DailyCheckInViewModel.kt; DailyCheckInScreen.kt: collectAsStateWithLifecycle() | ☐ |
| 11 | UI State + StateFlow + unidirectional data flow<br>UI State + StateFlow + aliran data satu arah | DailyCheckInUiState.kt; DailyCheckInViewModel.kt: state, onEvent(); private _state | ☐ |
| 12 | Navigation Compose: NavController, NavHost, route, argument<br>Navigation Compose: NavController, NavHost, route, argumen | CalmaNavHost.kt; Routes.kt; screen/assessment/{assessmentId}; see 7.5 | ☐ |
| 13 | Coroutines: suspend function, scope, dispatcher, error handling<br>Coroutine: suspend function, scope, dispatcher, penanganan error | BaseCalmaViewModel.kt: launchTask(); RemoteCheckInRepository.kt: save(); DispatcherProvider.kt | ☐ |
| 14 | REST API / HTTP / JSON / Retrofit (or justified local/mock)<br>REST API / HTTP / JSON / Retrofit (atau lokal/mock beralasan) | CalmaApi.kt; RetrofitProvider.kt; DailyEntryDto.kt; FakeCheckInRepository for test/demo only | ☐ |
| 15 | Repository Pattern<br>Repository Pattern | CheckInRepository.kt; RemoteCheckInRepository.kt; FakeCheckInRepository.kt | ☐ |
| 16 | Room: Entity, DAO, Database, CRUD, Flow<br>Room: Entity, DAO, Database, CRUD, Flow | CalmaDatabase.kt; EducationEntity.kt; EducationDao.kt: upsert/observe/delete; DraftEntity.kt; DraftDao.kt | ☐ |
| 17 | DataStore (Preferences) / offline-first<br>DataStore (Preferences) / offline-first | SettingsDataStore.kt: reminderEnabled, theme, reducedMotion; Room cached education/nonclinical draft | ☐ |
| 18 | Device feature: permission + camera/media OR location<br>Fitur perangkat: izin + kamera/media ATAU lokasi | AvatarCameraScreen.kt; CameraXController.kt; ProfileViewModel.kt; ActivityResultContracts.RequestPermission + PickVisualMedia | ☐ |
| 19 | WorkManager and/or Notification<br>WorkManager dan/atau notifikasi | DailyReminderWorker.kt; ReminderScheduler.kt; NotificationPermission.kt | ☐ |
| 20 | Automated test: unit or Compose UI test<br>Pengujian otomatis: unit atau Compose UI test | ScreeningScorerTest.kt; DailyCheckInViewModelTest.kt; AvatarPermissionUiTest.kt | ☐ |
| 21 | Compose animation / performance pass / polishing<br>Animasi Compose / optimasi performa / penyempurnaan | LumiMascot.kt: animateFloatAsState; MotionPolicy.kt; stable keys in HistoryScreen.kt | ☐ |

## Routes (single NavHost; start splash)

| Route | Composable | Arguments | Start |
|---|---|---|---|
| splash | SplashScreen | — | Y |
| welcome | OnboardingScreen | — | N |
| login | LoginScreen | — | N |
| register | RegisterScreen | — | N |
| reset-password | ResetPasswordScreen | — | N |
| consent | ConsentScreen | — | N |
| student/home | HomeScreen | — | N |
| student/mind | MindScreen | — | N |
| student/space | SpaceScreen | — | N |
| student/checkin | DailyCheckInScreen | — | N |
| student/progress | ProgressScreen | — | N |
| student/history | HistoryScreen | — | N |
| student/diary | DiaryScreen | — | N |
| student/diary/edit?entryId={entryId} | DiaryEditScreen | entryId: UUID? | N |
| student/profile | ProfileScreen | — | N |
| student/profile/edit | ProfileEditScreen | — | N |
| student/profile/avatar | AvatarSourceScreen | — | N |
| student/profile/avatar/camera | AvatarCameraScreen | — | N |
| student/profile/avatar/preview | AvatarPreviewScreen | local temporary URI via SavedStateHandle; never URI in URL | N |
| student/privacy | PrivacyScreen | — | N |
| student/notifications | NotificationsScreen | — | N |
| student/screening/intro/{instrumentCode} | ScreeningIntroScreen | instrumentCode: enum; assignment required for specific | N |
| screen/assessment/{assessmentId} | ScreeningFormScreen | assessmentId: UUID | N |
| student/result/{assessmentId} | ScreeningResultScreen | assessmentId: UUID | N |
| student/assignments | AssignmentListScreen | — | N |
| student/care | CareScreen | — | N |
| student/care/request | ConsultationRequestScreen | — | N |
| student/care/plan/{caseId} | CarePlanScreen | caseId: UUID | N |
| student/lumi | LumiChatScreen | — | N |
| student/lumi/context | LumiContextScreen | — | N |
| student/community | CommunityScreen | — | N |
| student/community/post/{postId} | CommunityPostScreen | postId: UUID | N |
| student/community/create | CreatePostScreen | — | N |
| student/education | EducationScreen | — | N |
| student/education/{contentId} | EducationDetailScreen | contentId: UUID | N |
| safety | SafetyScreen | — | N |
| psych/dashboard | PsychDashboardScreen | — | N |
| psych/patients | PatientListScreen | — | N |
| psych/patients/{caseId} | PatientDetailScreen | caseId: UUID | N |
| psych/assessment/{caseId} | ClinicalAssessmentScreen | caseId: UUID | N |
| psych/recommendations/{caseId} | RecommendationReviewScreen | caseId: UUID | N |
| psych/diagnoses/{caseId} | DiagnosisScreen | caseId: UUID | N |
| psych/care-plan/{caseId} | CarePlanEditScreen | caseId: UUID | N |
| psych/schedule | ScheduleScreen | — | N |
| psych/knowledge | KnowledgeBaseScreen | — | N |
| psych/knowledge/{ruleId} | KnowledgeRuleScreen | ruleId: UUID | N |
| psych/profile | ProfessionalProfileScreen | — | N |

| admin/dashboard | AdminDashboardScreen | — | N |
| admin/users | AdminUsersScreen | — | N |
| admin/users/{userId} | AdminUserDetailScreen | userId: UUID | N |
| admin/manage | AdminManageScreen | — | N |
| admin/verifications | AdminVerificationsScreen | — | N |
| admin/verifications/{verificationId} | AdminVerificationDetailScreen | verificationId: UUID | N |
| admin/reports | AdminReportsScreen | — | N |
| admin/reports/{reportId} | AdminReportDetailScreen | reportId: UUID | N |
| admin/audit | AdminAuditScreen | — | N |
| admin/settings | AdminSettingsScreen | — | N |

## Evidence gate
Actual file and function, build success, test results, and demonstration. Admin Android has 10 guarded routes; desktop is postponed. Denied, confirm, loading, empty and error are UI states. Camera only after optional request.
