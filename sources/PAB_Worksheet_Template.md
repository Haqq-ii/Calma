# **Mobile Application Development — Final Project Worksheet**

Choose your own project idea freely. The only hard constraint is that your app must demonstrably use the features taught in this. Fill in every section.

1. # **Team Identity**

Group Name: \_\_\_

| No. | Full Name | Student ID | Role |
| :---- | :---- | :---- | :---- |
| 1 |  |  |  |
| 2 |  |  |  |
| 3 |  |  |  |
| 4 |  |  |  |
| 5 |  |  |  |

Role examples: UI/Compose lead, ViewModel/logic lead, data/API lead, testing lead, documentation lead.

2. # **Mandatory Project Requirements**

Your project idea is free, but these requirements are COMPULSORY and graded. Every row below must be demonstrably present in your final app, with a specific class or file name as evidence. If your chosen idea genuinely cannot use a particular topic, you must still show you considered it and justify the gap \-- an empty row is not acceptable.

1. ## **OOP Requirement** 

Your app must use real object-oriented design, not only data classes and Composable functions. At minimum, your submission must include:

* At least one interface or abstract class with at least two concrete implementations (e.g. a Repository interface with a Local and a Remote/Fake implementation; or a sealed class/interface hierarchy for UI events or navigation destinations).

* At least one real use of inheritance (a base class extended by a subclass), with a clear reason for the hierarchy, not inheritance for its own sake.

* Correct use of visibility modifiers (private/internal) to encapsulate implementation details inside your classes (e.g. a private MutableStateFlow exposed as a public read-only StateFlow is a valid example).

* Correct, deliberate null-safety handling (?., ?:, let, requireNotNull) at the points where it matters, not blanket use of \!\!.

| OOP concept used | Class / file name | One-sentence reason |
| :---- | :---- | :---- |
| Interface or abstract class |  |  |
| Concrete implementation \#1 |  |  |
| Concrete implementation \#2 |  |  |
| Inheritance (base \-\> subclass) |  |  |

This OOP structure must match what you draw in Section 7e (Class Diagram) below \-- the class/file names in both places should be identical.

2. ## **Coverage Checklist**

For each row, check the box and write exactly where that topic appears in your app (class/file/function name). Leave nothing blank \-- if a topic genuinely does not apply to your idea, write why, do not skip the row.

| Topic  | ✓ | Where in your app (class/file/function) |
| :---- | :---- | :---- |
| Kotlin essentials: variables, control flow, functions | ☐ |  |
| OOP: class, inheritance, abstract class, interface, visibility, overriding, null safety | ☐ |  |
| Data class, enum, companion object, extension function, collections | ☐ |  |
| Lambda, higher-order function, map/filter/sortedBy, scope functions | ☐ |  |
| Jetpack Compose basics: @Composable, Modifier, Button, TextField, event handler | ☐ |  |
| Layout: Column, Row, Box, Scaffold, Material 3 components | ☐ |  |
| State: remember, rememberSaveable, mutableStateOf, recomposition, state hoisting | ☐ |  |
| LazyColumn / LazyRow / LazyVerticalGrid, Card, Material 3 theme | ☐ |  |
| UI/UX: visual hierarchy, consistency, accessibility, adaptive layout | ☐ |  |
| MVVM: separation of concerns, ViewModel, lifecycle | ☐ |  |
| UI State \+ StateFlow \+ Unidirectional Data Flow | ☐ |  |
| Navigation Compose: NavController, NavHost, route, argument | ☐ |  |
| Coroutines: suspend function, scope, dispatcher, error handling | ☐ |  |
| REST API / HTTP / JSON / Retrofit (OR a justified local/mock data source) | ☐ |  |
| Repository Pattern | ☐ |  |
| Room: Entity, DAO, Database, CRUD, Flow (OR justified if not applicable) | ☐ |  |
| DataStore (Preferences) / offline-first | ☐ |  |
| Device feature: permission \+ camera/media OR location | ☐ |  |
| WorkManager and/or Notification | ☐ |  |
| Automated test: at least one unit test or Compose UI test | ☐ |  |
| Compose animation / performance pass / polishing | ☐ |  |

3. # **Project Identity**

| Field | Your Answer |
| :---- | :---- |
| App name |  |
| Tagline (one sentence) |  |
| Package name (your choice, e.g. com.groupN.appname) |  |
| Repository link |  |

 

4. # **Problem & User Need**

What problem does your app solve? Who is the user, and when/why would they open this app?

| Your answer |
| :---- |
|  |
|  |
|  |
|  |

5. # **Core Features (for Expo)**

| \# | Feature | Description | Skill |
| :---- | :---- | :---- | :---- |
| 1 |  |  |  |
| 2 |  |  |  |
| 3 |  |  |  |
| 4 |  |  |  |
| 5 |  |  |  |

6. # **Stretch Features (optional)**

| \# | Feature | Description | Skill |
| :---- | :---- | :---- | :---- |
| 1 |  |  |  |
| 2 |  |  |  |

7. # **System Design**

Draw or paste each diagram in its box below. You may sketch by hand and attach a photo, or draw with any tool (draw.io, Mermaid, Lucidchart, Figma, etc.) and paste the image into the box.

1. ## **Use Case Diagram (required)**

Show the actor(s) and every main use case (user-app interaction) your app supports. This must match the features listed in Section 5\.

| Use Case Diagram   |
| :---- |

2. ## **Interface Design / Wireframes (required)**

Sketch the visual layout (wireframe or mockup) of each main screen listed below in Screen List \-- placement of buttons, text fields, images, lists, etc. Label each sketch with its screen name. Low-fidelity hand sketches are fine; this is about layout decisions, not visual polish.

| Interface Design / Wireframes   |
| :---- |

3. ## **Screen Navigation Flowchart (required)**

Boxes \= screens, arrows \= user actions/navigation. Example notation: \[Screen A\] \--(tap button)--\> \[Screen B\].

| Flowchart   |
| :---- |

## 

4. ## **Screen List**

| Screen Name | Purpose | Key UI Elements |
| :---- | :---- | :---- |
|  |  |  |
|  |  |  |
|  |  |  |
|  |  |  |

   5. ## **Navigation Graph / Route Table (required)**

List every Jetpack Navigation route in your actual NavHost \-- this is the technical counterpart to the user-level flowchart above, and is your direct evidence Navigation Compose row in Section 2.2.

| Route name | Composable / Screen | Arguments passed | Start destination? (Y/N) |
| :---- | :---- | :---- | :---- |
|  |  |  |  |
|  |  |  |  |
|  |  |  |  |
|  |  |  |  |
|  |  |  |  |
|  |  |  |  |

6. ## **Class Diagram (required)**

Show your UI, ViewModel, Repository (interface \+ implementations), and data model classes with their relationships (implements / extends / has-a). Class and file names here must match Section 2.1 exactly.

| Class Diagram   |
| :---- |

7. ## **Entity-Relationship Diagram (required if using Room)**

Show the relationships between tables. 

| ERD   |
| :---- |

8. ## **Sequence Diagram (optional)**

Optional. Useful if your app has a non-trivial async flow (e.g. UI \-\> ViewModel \-\> Repository \-\> Retrofit/Room) you want to show in detail.

| Sequence Diagram (optional)   |
| :---- |

8\. 

8. # **Data & Architecture**

   1. ## **API Endpoint(s), if used**

| Endpoint URL | Method | Request / Response Notes |
| :---- | :---- | :---- |
|  |  |  |
|  |  |  |

   2. ## **Architecture Layers**

| Layer | Class Name | Responsibility |
| :---- | :---- | :---- |
| UI (Composable) |  |  |
| ViewModel |  |  |
| Repository (interface) |  |  |
| Repository (concrete implementation) |  |  |
| Data source (Room/Retrofit/DataStore) |  |  |

9. # **Permissions Required**

| Permission | Justification |
| :---- | :---- |
|  |  |
|  |  |

