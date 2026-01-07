package www.spring.com.springbatch.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import www.spring.com.springbatch.entity.Cliente;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {


}
