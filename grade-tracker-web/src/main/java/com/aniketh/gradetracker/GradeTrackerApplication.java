package com.aniketh.gradetracker;

import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.theme.Theme;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Starting point of the web app.
 * @Theme loads src/main/frontend/themes/gradetracker/styles.css for the whole app.
 */
@SpringBootApplication
@Theme("gradetracker")
public class GradeTrackerApplication implements AppShellConfigurator {

    public static void main(String[] args) {
        SpringApplication.run(GradeTrackerApplication.class, args);
    }
}
