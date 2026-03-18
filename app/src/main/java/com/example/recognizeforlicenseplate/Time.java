package com.example.recognizeforlicenseplate;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.text.ParseException;
import java.util.concurrent.TimeUnit;

public class Time {
    // 获取当前时间的字符串表示形式，格式为 "yyyy-MM-dd HH:mm:ss"
    public static String getCurrentTime() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        return sdf.format(new Date());
    }

    public static String getDuration(String startTimeStr, String endTimeStr) {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        try {
            Date startTime = format.parse(startTimeStr);
            Date endTime = format.parse(endTimeStr);

            long durationInMillis = endTime.getTime() - startTime.getTime();

            // 计算天数、小时、分钟和秒数
            long days = TimeUnit.MILLISECONDS.toDays(durationInMillis);
            durationInMillis -= TimeUnit.DAYS.toMillis(days);
            long hours = TimeUnit.MILLISECONDS.toHours(durationInMillis);
            durationInMillis -= TimeUnit.HOURS.toMillis(hours);
            long minutes = TimeUnit.MILLISECONDS.toMinutes(durationInMillis);
            durationInMillis -= TimeUnit.MINUTES.toMillis(minutes);
            long seconds = TimeUnit.MILLISECONDS.toSeconds(durationInMillis);

            return days + "天" + hours + "小时" + minutes + "分" + seconds + "秒";
        } catch (ParseException e) {
            e.printStackTrace();
            return "时间格式错误";
        }
    }
}
