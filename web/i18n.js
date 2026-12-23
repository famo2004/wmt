/* WMT web localization: Persian (default) + English.
   Static HTML is translated by walking text nodes/attributes; dynamic DOM is translated
   automatically through a MutationObserver so existing JS messages need no rewrite. */
(function (root) {
  'use strict';

  const EN = {
    // Navigation / home
    'تماشا': 'Watch',
    'پشتیبانی': 'Support',
    'نسخه‌ی جدید در دسترس است': 'New version available',
    'دانلود APK اندروید': 'Download Android APK',
    'دانلود نسخه‌ی ویندوز': 'Download Windows version',
    'به‌روزرسانی نسخه‌ی وب': 'Update web version',
    'بستن': 'Close',
    'نام تو': 'Your name',
    'نامت را بنویس': 'Enter your name',
    'اول نامت را بنویس.': 'Enter your name first.',
    'اتاق ویدیو': 'Video room',
    'فیلم روی هر دو · بدون مصرف دیتا': 'Movie on both · no data usage',
    'ساختن اتاق جدید': 'Create new room',
    'ورود با کد': 'Join with code',
    'اتاق موزیک': 'Music room',
    'پخش همزمان موزیک · صف مشترک تا ۱۰ آهنگ': 'Synchronized music · shared queue up to 10 tracks',
    'اتاق‌های اخیر': 'Recent rooms',
    'اتاق‌های ویدیو': 'Video rooms',
    'اتاق‌های موزیک': 'Music rooms',
    'اتاق ویدیویی ثبت نشده است': 'No video rooms yet',
    'اتاق موزیکی ثبت نشده است': 'No music rooms yet',
    'پیام شما به ربات تلگرام @faamo_bot ارسال می‌شود و در اسرع وقت رسیدگی خواهد شد.': 'Your message will be sent to the @faamo_bot Telegram bot and handled as soon as possible.',
    'تلگرام @faamo_bot': 'Telegram @faamo_bot',
    'دانلود نسخه‌ها': 'Downloads',
    'صفحه‌ی انتشارها': 'Releases page',
    // Dialogs / generic buttons
    'نام دلخواه اتاق': 'Custom room name',
    'برای پیدا کردن راحت‌تر اتاق کنار کد، یک نام انتخاب کن.': 'Choose a name to find the room easily next to its code.',
    'مثلاً اتاق موزیک دوستان': "e.g. Friends' music room",
    'ذخیره': 'Save',
    'انصراف': 'Cancel',
    'ورود به اتاق': 'Join room',
    'کد ۸ حرفی اتاق را وارد کن.': 'Enter the 8-character room code.',
    'ورود': 'Join',
    'خروج از اتاق': 'Leave room',
    'پنجره شناور (ماندن در اتاق)': 'Floating window (stay in room)',
    'کپی کد اتاق': 'Copy room code',
    'اعضا': 'Members',
    'چت': 'Chat',
    'بستن اتاق برای همه': 'Close room for everyone',
    'بستن اتاق': 'Close room',
    'تغییر فیلم': 'Change movie',
    'فیلم': 'Movie',
    'متن آهنگ': 'Lyrics',
    'زیرنویس': 'Subtitles',
    'تایمر خواب': 'Sleep timer',
    'خروج': 'Leave',
    'کپی کد اتاق': 'Copy room code',
    'اعضا': 'Members',
    // Room / stage
    'کپی لینک اتاق': 'Copy room link',
    'اشتراک‌گذاری اتاق': 'Share room',
    'کپی لینک': 'Copy link',
    'اشتراک‌گذاری': 'Share',
    'خروج کامل از اتاق': 'Leave room completely',
    'تغییر فیلم': 'Change movie',
    'فیلم را انتخاب کن': 'Choose movie',
    'کد اتاق کپی شد': 'Room code copied',
    'کد اتاق: ': 'Room code: ',
    'پخش / توقف': 'Play / Pause',
    'پخش یا توقف': 'Play or pause',
    '۱۰ ثانیه عقب': 'Back 10 seconds',
    '۱۰ ثانیه جلو': 'Forward 10 seconds',
    'رفتن به زمان': 'Jump to time',
    'پنجره‌ی شناور': 'Floating window',
    'تمام‌صفحه': 'Fullscreen',
    'پخش‌کننده شناور': 'Floating player',
    'قبلی': 'Previous',
    'بعدی': 'Next',
    'متن آهنگ': 'Lyrics',
    'کنترل موزیک': 'Music controls',
    'صف پخش': 'Queue',
    'صف موزیک': 'Music queue',
    'زمان پخش موزیک': 'Music playback time',
    'آهنگ قبلی': 'Previous track',
    'آهنگ بعدی': 'Next track',
    'افزودن موزیک': 'Add music',
    'تکرار صف': 'Repeat queue',
    'نمایش صف پخش': 'Show queue',
    'موزیکی انتخاب نشده': 'No music selected',
    // Avatar / reactions
    'اعضا': 'Members',
    'پنل اتاق': 'Room panel',
    'پیامت را بنویس...': 'Write a message...',
    'ارسال': 'Send',
    'خنده': 'Laugh',
    'تعجب': 'Wow',
    'آتش': 'Fire',
    'بمب': 'Bomb',
    'گریه': 'Cry',
    // Music dialog / subtitles / support
    'انتخاب فیلم': 'Choose movie',
    'لینک مستقیم فیلم (MP4 / HLS)': 'Direct movie link (MP4 / HLS)',
    'https://.../movie.mp4 یا .m3u8': 'https://.../movie.mp4 or .m3u8',
    'لینک باید با http:// یا https:// شروع شود.': 'Link must start with http:// or https://.',
    'تأیید لینک': 'Confirm link',
    'فایل محلی (حالت هر دو فیلم را داریم):': 'Local file (both-have-movie mode):',
    'یا اگر هر دو نفر فایل را دارید، هر دستگاه نسخه‌ی خودش را پخش می‌کند؛ بدون آپلود و بدون کپی:': 'Or if both of you have the file, each device plays its own copy; no upload or copy needed:',
    'آپلود و پخش برای همه': 'Upload and play for everyone',
    'آپلود و افزودن به صف': 'Upload and add to queue',
    'آپلود سریع تا ۱۰ موزیک (خودکار برای همه پخش می‌شود):': 'Quick upload up to 10 tracks (auto-played for everyone):',
    'آپلود سریع تا ۱۰ موزیک (به صف اضافه می‌شود؛ پخش با دکمه‌ی پخش):': 'Quick upload up to 10 tracks (added to queue; press Play to start):',
    'افزودن لینک': 'Add link',
    'لینک مستقیم فایل صوتی (هر خط یک لینک، فقط https در وب):': 'Direct audio links (one per line, HTTPS only on web):',
    'ظاهر زیرنویس (فقط روی این دستگاه)': 'Subtitle appearance (this device only)',
    'زیرنویس‌های داخل فیلم:': 'Subtitles inside the movie:',
    'دریافت کامل فایل و استخراج زیرنویس': 'Download full file and extract subtitles',
    'زیرنویسی اضافه نشده.': 'No subtitle added.',
    'حذف زیرنویس': 'Remove subtitle',
    'اندازه‌ی زیرنویس:': 'Subtitle size:',
    'پس‌زمینه‌ی زیرنویس': 'Subtitle background',
    'شفافیت پس‌زمینه:': 'Background opacity:',
    'رنگ متن': 'Text color',
    'متن ضخیم (بولد)': 'Bold text',
    'مشکی': 'Black',
    'بدون پس‌زمینه': 'No background',
    'ارغوانی': 'Purple',
    'زرد': 'Yellow',
    'آبی': 'Blue',
    'فیروزه‌ای': 'Cyan',
    'سبز': 'Green',
    'نارنجی': 'Orange',
    'صورتی': 'Pink',
    'سفید': 'White',
    '٪': '%',
    // Theme names
    'بنفش': 'Purple',
    'سرمه‌ای': 'Navy',
    // Sleep timer dialog
    'تایمر خواب': 'Sleep timer',
    'پخش ویدیو بعد از زمان انتخاب‌شده خودکار متوقف می‌شود.': 'Playback stops automatically after the selected time.',
    '۱۵ دقیقه': '15 minutes',
    '۳۰ دقیقه': '30 minutes',
    '۴۵ دقیقه': '45 minutes',
    '۱ ساعت': '1 hour',
    'خاموش کردن تایمر': 'Turn off timer',
    'خاموش': 'Off',
    'تایمر خواب تمام شد': 'Sleep timer finished',
    'تایمر خواب تا ': 'Sleep timer until ',
    // Join/jump/room full dialogs
    'اتاق پر است': 'Room is full',
    'این اتاق ۸ نفر دارد.': 'This room has 8 members.',
    'باشه': 'OK',
    'کد اتاق را وارد کن': 'Enter room code',
    'زمان درست وارد کن.': 'Enter a valid time.',
    'مثلاً 12:34 یا 1:05:20': 'e.g. 12:34 or 1:05:20',
    'تأیید': 'Confirm',
    'بازگشت به اتاق': 'Back to room',
    'پیام شما': 'Your message',
    // Static and dynamic JS messages
    'اول یک فیلم یا سریال انتخاب کن.': 'Choose a movie or series first.',
    'اول یک یا چند فایل صوتی انتخاب کن.': 'Choose one or more audio files first.',
    'این موزیک پخش نشد؛ لینک یا فایل را بررسی کن.': 'This music could not play; check the link or file.',
    'فیلم پخش نشد. لینک یا فایل را بررسی کن.': 'The movie could not play. Check the link or file.',
    'حداکثر ۱۰ موزیک در صف جا دارد': 'The queue holds up to 10 tracks',
    'این آهنگ از قبل در صف است': 'This track is already in the queue',
    'این آهنگ دیگر در صف نیست': 'This track is no longer in the queue',
    'لینک یا فایل معتبر نیست': 'Invalid link or file',
    'در وب فقط لینک https پذیرفته می‌شود': 'Only HTTPS links are accepted on the web',
    'صف موزیک تغییر کرده؛ دوباره تلاش کن': 'The music queue changed; try again',
    'حجم اطلاعات صف بیشتر از حد مجاز است': 'Queue data is larger than the allowed limit',
    'فایل با نام، حجم و مدت این آهنگ نمی‌خواند': 'The file name, size, or duration does not match this track',
    'فقط میزبان می‌تواند صف را عوض کند': 'Only the host can change the queue',
    'صف موزیک به‌روز نشد': 'The music queue was not updated',
    'اتاق برای همه بسته شد.': 'The room was closed for everyone.',
    'اتاق برای همه بسته شود؟': 'Close the room for everyone?',
    'میزبان اتاق را بست.': 'The host closed the room.',
    'میزبان شما را از اتاق حذف کرد.': 'The host removed you from the room.',
    'این اتاق توسط میزبان بسته شده و کد آن دیگر معتبر نیست.': 'This room was closed by the host and its code is no longer valid.',
    'این اتاق بسته شده و کد آن دیگر معتبر نیست.': 'This room is closed and its code is no longer valid.',
    'فقط ': 'Only ',
    ' آهنگ جا داشت؛ بقیه اضافه نشد': ' tracks fit; the rest were not added',
    'فایل صوتی نیست: ': 'Not an audio file: ',
    'خواندن اطلاعات صوتی ممکن نشد: ': 'Could not read audio metadata: ',
    ' فایل روی این دستگاه آماده شد؛ بدون آپلود و بدون کپی.': ' files are ready on this device; no upload or copy needed.',
    'فایل‌های مشترک به صف موزیک اضافه شد': 'Shared files were added to the music queue',
    'فایل این دستگاه به آهنگ وصل شد': 'This device file was linked to the track',
    'اول فایل این آهنگ را روی این دستگاه انتخاب کن': 'Choose this track’s file on this device first',
    'فایل این آهنگ را روی این دستگاه انتخاب کن': 'Choose this track’s file on this device',
    'لینک‌ها به صف موزیک فرستاده شد': 'Links were sent to the music queue',
    'نسخه‌ی فیلم خودت را انتخاب کن': 'Choose your own movie copy',
    'فایل فقط روی این دستگاه پخش می‌شود. برای پخش روی بقیه، لینک یا حالت «هر دو فیلم را داریم» را انتخاب کن.': 'The file plays only on this device. To play for others, choose a link or both-have-movie mode.',
    'نسخه‌ی محلی فیلم روی این دستگاه آماده شد': 'The local movie copy is ready on this device',
    'فایل انتخاب‌شده: ': 'Selected file: ',
    'فیلم برای همه تنظیم شد': 'Movie set for everyone',
    'آهنگ برای همه اضافه شد': 'Track added for everyone',
    'آهنگ جایگزین شد': 'Track replaced',
    'آهنگ آپلود شد و برای همه پخش شد!': 'Track uploaded and played for everyone!',
    ' آهنگ آپلود شد و به صف اضافه شد؛ برای پخش دکمه‌ی پخش را بزن.': ' track(s) uploaded and added to queue; press Play to start.',
    'آهنگ آپلود و به صف اضافه شد؛ پخش فعلی ادامه دارد.': 'Track uploaded and added to queue; current playback continues.',
    'آپلود موزیک ناموفق بود': 'Music upload failed',
    'آپلود ناموفق بود؛ اتصال اینترنت یا حجم فایل را بررسی کن.': 'Upload failed; check your internet connection or file size.',
    'هیچ فایل صوتی معتبری آپلود نشد.': 'No valid audio files were uploaded.',
    'در حال آپلود (': 'Uploading (',
    'لینک اتاق کپی شد': 'Room link copied',
    'کپی نشد: ': 'Copy failed: ',
    'لینک اتاق: ': 'Room link: ',
    'ورود دوباره': 'Rejoin',
    'تغییر نام اتاق': 'Rename room',
    'حذف': 'Delete',
    'در اتاق': 'In room',
    'میزبان': 'Host',
    'مهمان': 'Guest',
    'تو': 'You',
    'کاربر': 'User',
    'موزیک': 'Music',
    'فایل مشترک': 'Shared file',
    'فایل هر دو': 'Both files',
    'توقف': 'Pause',
    'پخش': 'Play',
    'انتخاب فایل': 'Choose file',
    'جایگزین': 'Replace',
    'بدون تکرار': 'No repeat',
    'تکرار همه': 'Repeat all',
    'تکرار یکی': 'Repeat one',
    'برای افزودن + را بزن': 'Press + to add',
    'صف خالی است؛ لینک مستقیم یا فایل صوتی اضافه کن.': 'The queue is empty; add a direct link or audio file.',
    'فایل این آهنگ روی این دستگاه را انتخاب کن': 'Choose this track’s file on this device',
    'حذف موزیک از صف': 'Remove track from queue',
    'زیرنویس ': 'Subtitle ',
    'زیرنویس اضافه شد (': 'Subtitle added (',
    ' خط)': ' lines)',
    'زیرنویس جداگانه‌ای اضافه نشده.': 'No separate subtitle added.',
    'زیرنویس خالی یا نامعتبر بود': 'Subtitle was empty or invalid',
    'خواندن فایل زیرنویس ممکن نشد': 'Could not read subtitle file',
    'خودکار': 'Auto',
    'در حال استخراج مستقیم زیرنویس از داخل فایل...': 'Extracting embedded subtitles directly from the file...',
    'در حال دریافت کامل فایل برای استخراج زیرنویس...': 'Downloading the full file to extract subtitles...',
    ' استخراج شد و خودکار نمایش داده می‌شود.': ' file and shown automatically.',
    ' (بخشی از لینک خوانده شد)': ' (part of the link was read)',
    'زیرنویس متنی از داخل فایل ': 'Extracted text subtitle from ',
    'زیرنویس داخل ویدیو شناسایی شد.': 'Subtitle inside the video detected.',
    'زیرنویس داخل این فایل از نوع تصویری (PGS/VobSub) است و فقط در نسخه اندروید پشتیبانی می‌شود.': 'This file’s embedded subtitle is image-based (PGS/VobSub) and is supported only on Android.',
    'در داخل این فایل زیرنویس متنی پیدا نشد': 'No text subtitle was found inside this file',
    ' (یا فایل بزرگ‌تر از حد دانلود خودکار است)': ' (or the file is larger than the auto-download limit)',
    '. اگر فایل بزرگ است با دکمه‌ی زیر کامل دریافت و بررسی کن، یا زیرنویس جداگانه از پایین اضافه کن.': '. If the file is large, download and scan it fully with the button below, or add a separate subtitle below.',
    ' (خاموش)': ' (off)',
    'فایل فعلی: ': 'Current file: ',
    'موزیک در صف': 'tracks in queue',
    'ترک ': 'Track ',
    'فیلم برای همه تنظیم شد': 'Movie set for everyone',
    'متن آهنگ': 'Lyrics',
    'متن آهنگ خالی است': 'Lyrics are empty',
    'متن آهنگ ذخیره شد': 'Lyrics saved',
    'متن آهنگ به‌صورت دائمی ذخیره شد': 'Lyrics saved permanently',
    'خواندن فایل متن آهنگ ممکن نشد': 'Could not read lyrics file',
    'هیچ پیامی نیست. سلام کن!': 'No messages yet. Say hello!',
    'هنوز پیامی نیست. سلام کن!': 'No messages yet. Say hello!',
    'در حال نوشتن است...': 'is typing...',
    'فیلم از دستگاه مقابل': 'Film from the other device',
    'فرد مقابل فیلم را روی دستگاه خودش انتخاب کرده. تو هم همان فیلم را از دستگاه خودت انتخاب کن؛ فایلی بین دستگاه‌ها فرستاده نمی‌شود.': 'The other person chose the film on their device. Choose the same film from your own device too; no file is sent between devices.',
    'انتخاب فیلم از دستگاه من': 'Choose the film from my device',
    'فرد مقابل فیلم را انتخاب کرد': 'The other person selected the film',
    'توقف هنگام تایپ': 'Pause while typing',
    'توقف هنگام تایپ: روشن': 'Pause while typing: on',
    'توقف هنگام تایپ: خاموش': 'Pause while typing: off',
    'آیا موافقی که موقع تایپ فیلمت استپ بشه؟': 'Do you agree that your film will pause while you type?',
    'عدم توقف هنگام تایپ': 'Do not pause while typing',
    'عدم توقف هنگام تایپ: روشن': 'Do not pause while typing: on',
    'عدم توقف هنگام تایپ: خاموش': 'Do not pause while typing: off',
    'آیا موافقی که موقع تایپ دیگه استپ نشه فیلمت؟': 'Do you agree that your film won’t pause while you type?',
    'آره': 'Yes',
    'نه': 'No',
    'منتظر ورود بقیه...': 'Waiting for others...',
    'منتظر میزبان...': 'Waiting for host...',
    'در حال اتصال...': 'Connecting...',
    'اتصال قطع شد؛ دوباره وصل می‌شوم...': 'Connection lost; reconnecting...',
    'متصل': 'Connected',
    'منتظر ورود بقیه...': 'Waiting for others...',
    'WMT Music': 'WMT Music',
    'اتاق ویدیو': 'Video room',
    'موزیک': 'Music',
    'خطا': 'Error',
    'بستن': 'Close',
    'ذخیره': 'Save'
  };

  Object.assign(EN, {
    'انتخاب تم': 'Choose theme',
    'تایمر خواب تا': 'Sleep timer until',
    'فایل صوتی نیست:': 'Not an audio file:',
    'ترک': 'Track',
    'خط)': 'lines)',
    'زیرنویس متنی از داخل فایل': 'Text subtitle extracted from',
    'استخراج شد و خودکار نمایش داده می‌شود.': 'and shown automatically.',
    ' (بخشی از لینک خوانده شد)': ' (part of the link was read)',
    'سرور فیلم یا پراکسی اجازه‌ی خواندن زیرنویس داخلی این لینک را نداد': 'The movie server or proxy did not allow reading embedded subtitles from this link',
    'زیرنویس جداگانه از پایین اضافه کن یا بررسی کامل را امتحان کن.': 'Add a separate subtitle below or try the full scan.',
    'پاسخ سرور فیلم برای خواندن زیرنویس داخلی بیش از حد طول کشید.': 'The movie server took too long to read embedded subtitles.',
    'زیرنویس جداگانه از پایین اضافه کن یا دوباره تلاش کن.': 'Add a separate subtitle below or try again.',
    'این لینک از خواندن بخشی (Range) پشتیبانی نمی‌کند و حجم آن بیش از حد بررسی خودکار است.': 'This link does not support Range reads and is larger than the auto-scan limit.',
    'دکمه‌ی بررسی کامل یا زیرنویس جداگانه را استفاده کن.': 'Use the full scan button or add a separate subtitle.',
    'خواندن زیرنویس داخلی از این لینک ناموفق بود': 'Reading embedded subtitles from this link failed',
    'زیرنویس جداگانه از پایین اضافه کن.': 'Add a separate subtitle below.',
    'یا فایل بزرگ‌تر از حد دانلود خودکار است': 'or the file is larger than the auto-download limit',
    'فایل فعلی:': 'Current file:',
    'کد اتاق:': 'Room code:',
    'چند ژانر انتخاب کن تا پیشنهاد بدهیم.': 'Select some genres to get suggestions.',
    'سریال': 'Series',
    'نسخه‌ی': 'Version',
    'آماده‌ی دانلود است.': 'is ready to download.',
    'نسخه‌ی جدید WMT در دسترس است': 'New WMT version is available',
    'در حال نوشتن است...': 'is typing...',
    'خطا در اتصال': 'Connection error',
    'کپی لینک اتاق': 'Copy room link',
    'برای پخش ضربه بزن': 'Tap to play'
  });

  // Normalized dictionary (trim keys/values so text nodes with surrounding spaces match).
  const NORM = {};
  for (const k of Object.keys(EN)) NORM[k.trim()] = String(EN[k]).trim();

  // Exact keys only for very short words to avoid corrupting longer Persian words.
  const PHRASE_MIN = 5;
  const phraseKeys = Object.keys(NORM)
    .filter((k) => k.length >= PHRASE_MIN)
    .filter((k) => !['تو', 'پخش', 'حذف', 'توقف', 'موزیک', 'فیلم', 'میزبان', 'مهمان', 'کاربر', 'زیرنویس', 'ترک'].includes(k))
    .sort((a, b) => b.length - a.length);

  const hasFa = (s) => /[\u0600-\u06FF]/.test(String(s || ''));
  let lang = 'fa';
  let observer = null;
  const textOriginals = new WeakMap();
  const attrOriginals = new WeakMap();

  function getLang() {
    try { return localStorage.getItem('wmt_lang') === 'en' ? 'en' : 'fa'; } catch (_) { return lang === 'en' ? 'en' : 'fa'; }
  }

  function translate(raw) {
    if (getLang() !== 'en') return raw;
    const str = String(raw == null ? '' : raw);
    if (!hasFa(str)) return str;
    const m = str.match(/^(\s*)([\s\S]*?)(\s*)$/);
    const lead = m ? m[1] : '';
    const core = m ? m[2] : str;
    const trail = m ? m[3] : '';
    if (Object.prototype.hasOwnProperty.call(NORM, core)) return lead + NORM[core] + trail;
    let out = core;
    for (const key of phraseKeys) {
      if (out.indexOf(key) !== -1) out = out.split(key).join(NORM[key]);
    }
    out = out.replace(/،/g, ',');
    // Common dynamic patterns
    out = out.replace(/^فقط (.+?) آهنگ جا داشت؛ بقیه اضافه نشد$/, 'Only $1 tracks fit; the rest were not added');
    out = out.replace(/^ترک (.+)$/, 'Track $1');
    out = out.replace(/^زیرنویس (\d+)$/, 'Subtitle $1');
    out = out.replace(/(\d+) خط\)/g, '$1 lines)');
    out = out.replace(/^کاربر$/, 'User');
    return lead + out + trail;
  }

  function t(raw) { return translate(raw); }

  function shouldSkip(el) {
    try {
      if (!el) return false;
      const tag = el.nodeType === 1 ? el.tagName : (el.parentElement && el.parentElement.tagName);
      if (tag === 'SCRIPT' || tag === 'STYLE' || tag === 'TEXTAREA') return true;
      const holder = el.nodeType === 1 ? el : el.parentElement;
      return !!(holder && holder.closest && holder.closest('[data-no-i18n]'));
    } catch (_) { return false; }
  }

  function translateTextNode(node) {
    if (!node || shouldSkip(node)) return;
    const raw = node.nodeValue;
    if (!raw) return;
    if (lang === 'en') {
      if (!hasFa(raw)) return;
      const next = translate(raw);
      if (next !== raw) {
        if (!textOriginals.has(node)) textOriginals.set(node, raw);
        node.nodeValue = next;
      }
    } else if (textOriginals.has(node)) {
      const orig = textOriginals.get(node);
      textOriginals.delete(node);
      if (node.nodeValue !== orig) node.nodeValue = orig;
    }
  }

  function translateAttr(el, name) {
    if (!el || !el.getAttribute || shouldSkip(el)) return;
    const raw = el.getAttribute(name);
    if (!raw) return;
    if (lang === 'en') {
      if (!hasFa(raw)) return;
      const next = translate(raw);
      if (next !== raw) {
        let map = attrOriginals.get(el);
        if (!map) { map = {}; attrOriginals.set(el, map); }
        if (!Object.prototype.hasOwnProperty.call(map, name)) map[name] = raw;
        el.setAttribute(name, next);
      }
    } else {
      const map = attrOriginals.get(el);
      if (map && Object.prototype.hasOwnProperty.call(map, name)) {
        el.setAttribute(name, map[name]);
        delete map[name];
      }
    }
  }

  function walk(node) {
    if (!node) return;
    if (node.nodeType === 3) { translateTextNode(node); return; }
    if (node.nodeType !== 1 && node.nodeType !== 9 && node.nodeType !== 11) return;
    if (node.nodeType === 1) {
      if (shouldSkip(node)) return;
      for (const a of ['placeholder', 'title', 'aria-label']) translateAttr(node, a);
    }
    const children = node.childNodes;
    if (!children) return;
    for (let i = 0; i < children.length; i++) walk(children[i]);
  }

  function applyLanguage(next) {
    lang = next === 'en' ? 'en' : 'fa';
    try { localStorage.setItem('wmt_lang', lang); } catch (_) {}
    document.documentElement.lang = lang === 'en' ? 'en' : 'fa';
    document.documentElement.dir = lang === 'en' ? 'ltr' : 'rtl';
    document.documentElement.classList.toggle('lang-en', lang === 'en');
    document.documentElement.classList.toggle('lang-fa', lang === 'fa');
    const sel = document.getElementById('lang-select');
    if (sel) sel.value = lang;
    if (document.body) walk(document.body);
  }

  function startObserver() {
    if (observer || !document.body || typeof MutationObserver !== 'function') return;
    observer = new MutationObserver((mutations) => {
      for (const mut of mutations) {
        if (mut.type === 'characterData') {
          if (lang === 'en' && hasFa(mut.target.nodeValue)) translateTextNode(mut.target);
          else if (lang === 'fa' && textOriginals.has(mut.target)) translateTextNode(mut.target);
        } else if (mut.type === 'attributes' && mut.attributeName) {
          translateAttr(mut.target, mut.attributeName);
        } else if (mut.type === 'childList') {
          for (const n of mut.addedNodes) walk(n);
        }
      }
    });
    observer.observe(document.body, {
      childList: true,
      subtree: true,
      characterData: true,
      attributes: true,
      attributeFilter: ['placeholder', 'title', 'aria-label']
    });
  }

  function init() {
    lang = getLang();
    const sel = document.getElementById('lang-select');
    if (sel) {
      sel.value = lang;
      if (!sel._wmtBound) {
        sel._wmtBound = true;
        sel.addEventListener('change', () => applyLanguage(sel.value));
      }
    }
    applyLanguage(lang);
    startObserver();
  }

  root.WMTi18n = { getLang, translate, t, applyLanguage, init, dictionary: EN };

  if (typeof document !== 'undefined') {
    if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init);
    else init();
  }
})(typeof window !== 'undefined' ? window : globalThis);
