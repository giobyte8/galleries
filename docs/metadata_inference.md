# Metadata inference

## Capture date time

There are multiple files (images) that doesn't have a capture date time in its
exif metadata, instead it includes the capture date time in their file name

For example:
```text
2025-12-24T220627_IMG_3523_edit.jpeg
2026-01-26T161654_IMG_4148_edit.heic
2026-02-18T170844_IMG_4804.png
2025-12-15T133700_60b105f0-6bbb-4c5f-a09c-75725f60c909.jpg
2025-04-05T163350_E4344C5B-290C-4CDE-9D7C-1899E5FAE2A0.png
Screenshot_20241130_213529_sysui.png
20230703_093306.png
NA14-20211029155102a.jpg
```

And of course, there are as well files that doesn't have a capture date in its
exif metadata nor in its file name:
```text
cc42d91930af7147807fa1ac2e3cd861.jpg"
P_HPMAP-GUKE9-CJ859~5a697215e62feb8273c8dd8f40ad15e1.jpg"
52245753275_547f75d545_o.jpg"
Hiking group 1.jpeg"
```

I was thinking about using a GenAI text model to infer the capture date time
from such kind of files. Do you think it is a good task for an LLM?

### Follow ups

- Support for video files
- Enable support for already scanned files (Update metadata on rescans)
- Handle edited versions of files (jpeg and jpg extension). See iPhone 2025 12 images
