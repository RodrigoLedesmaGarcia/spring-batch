package www.spring.com.springbatch.config;

import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.StepExecutionListener;
import org.springframework.batch.core.listener.SkipListenerSupport;
import org.springframework.batch.item.file.FlatFileParseException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import www.spring.com.springbatch.dto.ClienteDTO;
import www.spring.com.springbatch.entity.Cliente;

@Component
public class ErrorSkipListener extends SkipListenerSupport<ClienteDTO, Cliente>
        implements StepExecutionListener {

    private final JdbcTemplate jdbcTemplate;
    private StepExecution stepExecution;

    public ErrorSkipListener(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void beforeStep(StepExecution stepExecution) {
        this.stepExecution = stepExecution;
    }

    @Override
    public void onSkipInRead(Throwable t) {
        String raw = null;
        if (t instanceof FlatFileParseException ex) {
            raw = ex.getInput();
        }
        insertError("READ", t, raw);
    }

    @Override
    public void onSkipInProcess(ClienteDTO item, Throwable t) {
        insertError("PROCESS", t, item != null ? item.getRawLine() : null);
    }

    @Override
    public void onSkipInWrite(Cliente item, Throwable t) {
        insertError("WRITE", t, item != null ? ("id=" + item.getId()) : null);
    }

    private void insertError(String phase, Throwable t, String rawLine) {
        // ✅ por seguridad: si por alguna razón no está seteado, no truena el job
        if (this.stepExecution == null) {
            jdbcTemplate.update(
                    "INSERT INTO batch_error(job_name, step_name, error_type, message, raw_line) VALUES (?,?,?,?,?)",
                    "UNKNOWN",
                    "UNKNOWN (" + phase + ")",
                    t.getClass().getSimpleName(),
                    t.getMessage(),
                    rawLine
            );
            return;
        }

        String jobName = stepExecution.getJobExecution().getJobInstance().getJobName();
        String stepName = stepExecution.getStepName();

        jdbcTemplate.update(
                "INSERT INTO batch_error(job_name, step_name, error_type, message, raw_line) VALUES (?,?,?,?,?)",
                jobName,
                stepName + " (" + phase + ")",
                t.getClass().getSimpleName(),
                t.getMessage(),
                rawLine
        );
    }
}
