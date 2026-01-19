package com.kida.ris_projet.views;

import com.kida.ris_projet.layouts.MainLayout;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;

@Route(value = "", layout = MainLayout.class)
public class MainView extends VerticalLayout {

    public MainView() {
        H1 titre = new H1("Bienvenue sur le projet RIS/HIS");
        Button bouton = new Button("Cliquez-moi", event -> {
            Notification.show("Bonjour Kida ! Le backend Spring Boot fonctionne.");
        });
        setAlignItems(Alignment.CENTER);
        add(titre, bouton);
    }
}