package www.spring.com.springbatch.controller;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class BatchCsvApplication {

    public static void main(String[] args) {
        SpringApplication.run(BatchCsvApplication.class, args);
    }

    // Lanzamos el Job manualmente al arrancar, con un parámetro único
    @Bean
    CommandLineRunner run(JobLauncher jobLauncher, Job importClientesJob) {
        return args -> jobLauncher.run(
                importClientesJob,
                new JobParametersBuilder()
                        .addLong("time", System.currentTimeMillis()) // parámetro único
                        .toJobParameters()
        );
    }
}
