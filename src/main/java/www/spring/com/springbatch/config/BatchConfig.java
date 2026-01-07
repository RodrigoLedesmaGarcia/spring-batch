package www.spring.com.springbatch.config;

import jakarta.persistence.EntityManagerFactory;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.database.JpaItemWriter;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.mapping.BeanWrapperFieldSetMapper;
import org.springframework.batch.item.file.mapping.DefaultLineMapper;
import org.springframework.batch.item.file.transform.DelimitedLineTokenizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.transaction.PlatformTransactionManager;
import www.spring.com.springbatch.dto.ClienteDTO;
import www.spring.com.springbatch.entity.Cliente;
import www.spring.com.springbatch.repository.ClienteRepository;

@Configuration
public class BatchConfig {

    @Bean
    public ItemProcessor<ClienteDTO, Cliente> processor(ClienteRepository repo) {
        return dto -> {
            if (dto.getEmail() == null || dto.getEmail().trim().isEmpty()) {
                throw new IllegalArgumentException("Email vacío");
            }
            if (repo.existsById(dto.getId())) {
                throw new IllegalArgumentException("Duplicado id=" + dto.getId());
            }
            return new Cliente(dto.getId(), dto.getNombre(), dto.getEmail());
        };
    }



    @Bean
    public JpaItemWriter<Cliente> writer(EntityManagerFactory emf) {
        JpaItemWriter<Cliente> writer = new JpaItemWriter<>();
        writer.setEntityManagerFactory(emf);
        return writer;
    }

    @Bean
    public Step importStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            FlatFileItemReader<ClienteDTO> reader,
            ItemProcessor<ClienteDTO, Cliente> processor,
            JpaItemWriter<Cliente> writer,
            ErrorSkipListener errorSkipListener
    ) {
        return new StepBuilder("importStep", jobRepository)
                .<ClienteDTO, Cliente>chunk(2, transactionManager)
                .reader(reader)
                .processor(processor)
                .writer(writer)

                // ✅ permite seguir aunque haya errores
                .faultTolerant()
                .skipLimit(1000)

                .skip(org.springframework.batch.item.file.FlatFileParseException.class)
                .skip(org.springframework.validation.BindException.class)

                // Ejemplos de cosas que quieres “skippables”
                .skip(NumberFormatException.class) // id no numérico
                .skip(IllegalArgumentException.class) // validación tuya
                .skip(org.springframework.dao.DataIntegrityViolationException.class) // PK duplicada, etc.

                // ✅ guardar error en tabla
                .listener((org.springframework.batch.core.SkipListener<? super ClienteDTO, ? super Cliente>) errorSkipListener)
                .listener((org.springframework.batch.core.StepExecutionListener) errorSkipListener)

                .build();
    }


    @Bean
    public Job importClientesJob(JobRepository jobRepository, Step importStep) {
        return new JobBuilder("importClientesJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(importStep)
                .build();
    }

    @Bean
    public FlatFileItemReader<ClienteDTO> reader() {
        FlatFileItemReader<ClienteDTO> reader = new FlatFileItemReader<>();
        reader.setResource(new ClassPathResource("clientes.csv"));
        reader.setLinesToSkip(1);

        DelimitedLineTokenizer tokenizer = new DelimitedLineTokenizer();
        tokenizer.setDelimiter(",");
        tokenizer.setNames("id", "nombre", "email");

        BeanWrapperFieldSetMapper<ClienteDTO> mapper = new BeanWrapperFieldSetMapper<>();
        mapper.setTargetType(ClienteDTO.class);

        DefaultLineMapper<ClienteDTO> lineMapper = new DefaultLineMapper<>() {
            @Override
            public ClienteDTO mapLine(String line, int lineNumber) throws Exception {
                ClienteDTO dto = super.mapLine(line, lineNumber);
                dto.setRawLine(line); // ✅ guardar crudo
                return dto;
            }
        };
        lineMapper.setLineTokenizer(tokenizer);
        lineMapper.setFieldSetMapper(mapper);

        reader.setLineMapper(lineMapper);
        return reader;
    }

}
