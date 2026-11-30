package org.delcom.ifs25051springbootcashflow.config;

import org.delcom.ifs25051springbootcashflow.adapter.ai.OpenAiFinanceService;
import org.delcom.ifs25051springbootcashflow.adapter.presenter.FinancePresenter;
import org.delcom.ifs25051springbootcashflow.adapter.repository.JdbcTransactionRepository;
import org.delcom.ifs25051springbootcashflow.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25051springbootcashflow.adapter.repository.SchemaInitializer;
import org.delcom.ifs25051springbootcashflow.adapter.storage.FileStorage;
import org.delcom.ifs25051springbootcashflow.domain.repository.IFinanceAiService;
import org.delcom.ifs25051springbootcashflow.domain.repository.ITransactionRepository;
import org.delcom.ifs25051springbootcashflow.domain.repository.IUserRepository;
import org.delcom.ifs25051springbootcashflow.usecase.AuthUseCase;
import org.delcom.ifs25051springbootcashflow.usecase.FinanceAiUseCase;
import org.delcom.ifs25051springbootcashflow.usecase.FinanceUseCase;
import org.delcom.ifs25051springbootcashflow.usecase.UserUseCase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.sql.DataSource;

/**
 * Composition root Spring: merakit dependency antar-layer.
 */
@Configuration
public class AppConfig {

    @Bean
    public IUserRepository userRepository(DataSource dataSource) {
        SchemaInitializer.initialize(dataSource);
        return new JdbcUserRepository(dataSource);
    }

    @Bean
    public ITransactionRepository transactionRepository(DataSource dataSource) {
        return new JdbcTransactionRepository(dataSource);
    }

    @Bean
    public FinanceUseCase financeUseCase(ITransactionRepository transactionRepository) {
        return new FinanceUseCase(transactionRepository);
    }

    @Bean
    public IFinanceAiService financeAiService(
            @Value("${app.openai.endpoint:}") String endpoint,
            @Value("${app.openai.key:}") String key,
            @Value("${app.openai.model:}") String model
    ) {
        return new OpenAiFinanceService(endpoint, key, model);
    }

    @Bean
    public FinanceAiUseCase financeAiUseCase(
            IFinanceAiService financeAiService,
            ITransactionRepository transactionRepository
    ) {
        return new FinanceAiUseCase(financeAiService, transactionRepository);
    }

    @Bean
    public AuthUseCase authUseCase(IUserRepository userRepository) {
        return new AuthUseCase(userRepository);
    }

    @Bean
    public UserUseCase userUseCase(IUserRepository userRepository) {
        return new UserUseCase(userRepository);
    }

    @Bean
    public FinancePresenter financePresenter() {
        return new FinancePresenter();
    }

    @Bean
    public FileStorage fileStorage(@Value("${app.upload-dir:uploads}") String uploadDir) {
        return new FileStorage(uploadDir);
    }

    @Bean
    public ApplicationRunner seedRootAdmin(
            AuthUseCase authUseCase,
            @Value("${app.root-username:admin}") String rootUsername,
            @Value("${app.root-password:admin}") String rootPassword
    ) {
        return args -> authUseCase.ensureRootAdmin(rootUsername, rootPassword);
    }

    @Bean
    public WebMvcConfigurer uploadResourceConfigurer(FileStorage fileStorage) {
        return new WebMvcConfigurer() {
            @Override
            public void addResourceHandlers(ResourceHandlerRegistry registry) {
                // Pastikan lokasi selalu berakhir dengan tepat satu "/", ada atau tidaknya foldernya.
                String location = StringUtils.trimTrailingCharacter(fileStorage.root().toUri().toString(), '/') + "/";
                registry.addResourceHandler("/uploads/**").addResourceLocations(location);
            }
        };
    }
}