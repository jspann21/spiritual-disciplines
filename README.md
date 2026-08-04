# Spiritual Disciplines

Spiritual Disciplines is an Android app for building a steady daily rhythm of Bible reading, prayer, Scripture memory, and reflection. It keeps the core practices in one place: a daily checklist, a guided reading plan, a prayer list, a memory verse review flow, and journal prompts.

## Screenshots

<table>
  <tr>
    <td align="center">
      <img src="docs/screenshots/today.png" width="220" alt="Today dashboard with verse of the day and discipline checklist" />
      <br />
      <strong>Today</strong>
    </td>
    <td align="center">
      <img src="docs/screenshots/bible.png" width="220" alt="Bible reading plan with daily passages and notes" />
      <br />
      <strong>Bible Reading</strong>
    </td>
    <td align="center">
      <img src="docs/screenshots/journal.png" width="220" alt="Daily journal prompts for reading, obedience, prayer, and gratitude" />
      <br />
      <strong>Journal</strong>
    </td>
    <td align="center">
      <img src="docs/screenshots/settings.png" width="220" alt="Settings for theme, translation, reading plan, and reminders" />
      <br />
      <strong>Settings</strong>
    </td>
  </tr>
</table>

## What It Does

- Tracks daily spiritual disciplines from a single Today screen.
- Shows a verse of the day with the selected Bible translation.
- Measures daily progress and optionally displays a streak counter.
- Lets each user choose which disciplines appear on the daily checklist.
- Saves reading notes, journal entries, prayer requests, memory verses, and completion history locally.

## Main Features

### Daily Dashboard

The Today tab gives a quick picture of the day: verse of the day, checklist progress, completion count, and the enabled disciplines. The checklist can include Bible reading, prayer, Scripture memory, journaling, gratitude, praying for someone, and obeying or applying truth from Scripture.

### Bible Reading

The Bible tab combines a daily reading plan with note-taking and a built-in reader. Passages can be checked off individually, opened directly in the reader, and reviewed later through reading history notes.

Included reading plans:

- M'Cheyne Reading Plan
- Chronological Bible-in-a-Year
- The Bible Recap
- Ligonier / Tabletalk
- Navigators / Discipleship Journal Plan
- Five Day Bible Reading Program
- F-260 / Foundations 260
- BibleProject Read Scripture

### Prayer

The Prayer tab keeps active and archived prayer requests organized by category. Requests can be marked as prayed, marked as answered, edited, archived, or deleted. When there are requests still unprayed for the day, the app can start a focused prayer session and step through them one at a time.

### Scripture Memory

The Memory tab stores verses for review and practice. Verses can be added by reference, fetched in the selected translation, hidden or revealed, and reviewed with practice modes like first-letter hints and fill-in-the-blank prompts. Review difficulty updates the next review date.

### Journal

The Journal tab gives simple prompts for daily reflection:

- What did I read?
- What should I obey?
- What should I pray about?
- What am I thankful for?

### Personalization

Settings include light, dark, or system theme; accent color; Bible translation; reading plan; plan start date or current plan day; dashboard item toggles; daily reminders; and cached Bible content management.

## Changelog

### 1.2.1 — August 4, 2026

- Added Android share-sheet support for saving shared text directly as a prayer request.
- Added optional prayer-request content with a database migration that preserves existing data.
- Kept next-day Bible reading navigation available after completing the current reading.
- Updated the Android build toolchain and improved Gradle synchronization performance.

### 1.2.0 — July 15, 2026

- Unified discipline tabs with consistent top controls, date navigation, cards, actions, and empty states.
- Improved Bible reading, prayer, memory, and journal behavior while fixing request races and parsing issues.
- Added Android data backup and strengthened networking, background work, cache handling, and app icons.

### 1.1.0 — July 14, 2026

- Added automatic, background, and manual GitHub release update checks.
- Redesigned Bible reader chapter navigation with symmetrical controls and destination labels.
- Persisted Bible reader font size and streamlined discipline screen headers.

### 1.0.1 — July 12, 2026

- Expanded the Bible reader with improved book and chapter selection, typography, and paragraph rendering.
- Added Bible font choices, memory review scheduling, expressive haptics, and SBL book abbreviations.
- Improved cache, network, database, rendering, and release-build performance and reliability.

### 1.0.0 — June 25, 2026

- Initial release with daily discipline tracking, Bible reading plans, prayer requests, Scripture memory, journaling, reminders, and personalization.

## Purpose

The app is designed to stay quiet and practical: open it, see the next faithful step, record what was done, and keep moving through the daily rhythm without needing several separate tools.
