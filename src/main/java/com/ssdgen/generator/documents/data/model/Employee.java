package com.ssdgen.generator.documents.data.model;

import com.ssdgen.generator.documents.data.generator.GenerationContext;
import com.ssdgen.generator.documents.data.generator.ModelGenerator;
import net.datafaker.Faker;

import java.util.Locale;

public class Employee {

    private String name;
    private Address address;

    public Employee(String name, Address address) {
        this.name = name;
        this.address = address;
    }

    public String getName() {
        return name;
    }

    public Address getAddress() {
        return address;
    }

    @Override
    public String toString() {
        return "Employee{" +
                "name='" + name +
                ", address=" + address +
                '}';
    }

    public static class Generator implements ModelGenerator<Employee> {
        // TODO HEADS AND CONTENT LISTS

        @Override
        public Employee generate(GenerationContext ctx) {
            Faker faker = new Faker(Locale.forLanguageTag(ctx.getLanguagePayslip()), ctx.getRandom());
            String name = faker.name().fullName();
            Address address = new Address.Generator().generate(ctx);

            return new Employee(name, address);
        }
    }
}
