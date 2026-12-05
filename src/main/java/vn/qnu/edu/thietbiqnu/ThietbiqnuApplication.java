package vn.qnu.edu.thietbiqnu;

import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Lớp khởi chạy chính của ứng dụng Web Quản lý Thiết bị Phòng học QNU.
 */
@SpringBootApplication
@EnableScheduling
public class ThietbiqnuApplication {

	public static void main(String[] args) {
		SpringApplication.run(ThietbiqnuApplication.class, args);
	}

	/**
	 * Bean đồng hồ hệ thống phục vụ kiểm soát khung giờ ca học và chốt trễ hạn nhất quán.
	 */
	@Bean
	public Clock systemClock() {
		return Clock.systemDefaultZone();
	}

}
