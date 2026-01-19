package com.kida.ris_projet.layouts;

import com.kida.ris_projet.views.*;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.theme.lumo.LumoUtility;

public class MainLayout extends AppLayout {

    public MainLayout() {
        // 1. Création de l'en-tête (Header)
        DrawerToggle toggle = new DrawerToggle(); // Le bouton "Hamburger" pour mobile

        H1 title = new H1("RIS/HIS Kida System");
        title.getStyle().set("font-size", "var(--lumo-font-size-l)")
                .set("margin", "0");

        // Ajout dans la barre du haut
        addToNavbar(toggle, title);

        // 2. Création du Menu Latéral (Drawer)
        SideNav nav = new SideNav();

        // --- Navigation ---
        nav.addItem(new SideNavItem("Accueil", MainView.class, VaadinIcon.HOME.create()));

        nav.addItem(new SideNavItem("Secrétariat (Admission)", SecretaryView.class, VaadinIcon.USER_CARD.create()));

        // --- NOUVEAU : Ajout de la Console Worklist ---
        nav.addItem(new SideNavItem("Console Worklist", WorklistManagerView.class, VaadinIcon.TASKS.create()));

        nav.addItem(new SideNavItem("Radiologue (Interprétation)", RadiologistView.class, VaadinIcon.DOCTOR.create()));

        nav.addItem(new SideNavItem("📡 Monitoring Live", MwlMonitoringView.class, VaadinIcon.CONNECT.create()));
        nav.addItem(new SideNavItem("Gestion Drag&Drop", WorklistDragDropView.class, VaadinIcon.EXCHANGE.create()));
        nav.addItem(new SideNavItem("Résultats & Rapports", ResultView.class, VaadinIcon.FILE_TEXT.create()));

        // Ajout d'un conteneur scrollable pour le menu
        Scroller scroller = new Scroller(nav);
        scroller.setClassName(LumoUtility.Padding.SMALL);

        // Ajout dans le tiroir latéral
        addToDrawer(scroller);
    }
}